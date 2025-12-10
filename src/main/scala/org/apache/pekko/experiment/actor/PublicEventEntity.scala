/*
 * Copyright 2025 GSM
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.pekko.experiment.actor

import com.fasterxml.jackson.annotation.{JsonSubTypes, JsonTypeInfo}

import java.util.concurrent.TimeUnit
import org.apache.pekko.actor.typed.{ActorRef, Behavior}
import org.apache.pekko.actor.typed.scaladsl.Behaviors
import org.apache.pekko.cluster.ddata.{PNCounter, PNCounterKey, SelfUniqueAddress}
import org.apache.pekko.cluster.ddata.typed.scaladsl.{DistributedData, Replicator}
import org.apache.pekko.cluster.sharding.typed.scaladsl.EntityTypeKey
import org.apache.pekko.cluster.ddata.typed.scaladsl.Replicator.{Get, GetResponse, GetSuccess, NotFound, ReadAll, Update, UpdateResponse, UpdateSuccess, WriteAll}
import org.apache.pekko.experiment.PublicEventsDirectory
import org.apache.pekko.experiment.PublicEventsDirectory.PublicEvent
import org.apache.pekko.util.Timeout
import org.joda.time.DateTime

import scala.util.Success

object PublicEventEntity {

  val TypeKey: EntityTypeKey[RequestMessage] =
    EntityTypeKey[RequestMessage]("PublicEventEntity")


  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
  @JsonSubTypes(
    Array(
      new JsonSubTypes.Type(value = classOf[SeatsReservation], name = "seatsReservation"),
      new JsonSubTypes.Type(value = classOf[PublicEventStock], name = "publicEventStock"),
      new JsonSubTypes.Type(value = classOf[CommittedSeats], name = "committedSeats"),
    )
  )
  sealed trait RequestMessage {
    def replyTo: ActorRef[ResponseMessage]
  }

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
  @JsonSubTypes(
    Array(
      new JsonSubTypes.Type(value = classOf[AvailableStock], name = "availableStock"),
      new JsonSubTypes.Type(value = classOf[InvalidEvent.type ], name = "invalidEvent"),
      new JsonSubTypes.Type(value = classOf[InvalidReservation.type ], name = "invalidReservation"),
      new JsonSubTypes.Type(value = classOf[EventsProgram], name = "eventsProgram"),
    )
  )
  sealed trait ResponseMessage

  case class SeatsReservation(seats: Int = 1,
                              replyTo: ActorRef[ResponseMessage])
      extends RequestMessage {
    require(seats > 0)
  }

  case class PublicEventStock(replyTo: ActorRef[ResponseMessage])
      extends RequestMessage

  case class AvailableStock(stock: Int, timeStamp: String)
      extends ResponseMessage

  case class SuccessReservation(reservationID: Long, timeStamp: String)
      extends ResponseMessage

  object InvalidEvent extends ResponseMessage

  object InvalidReservation extends ResponseMessage

  case class EventsProgram(program: Seq[PublicEvent],
                           timeStamp: Option[String] = None)
    extends ResponseMessage {

    def stamp: EventsProgram = {
      copy(timeStamp = Some(DateTime.now().toDateTimeISO.toString()))
    }
  }


  private case class CommittedSeats(value: Int = 0) extends RequestMessage {
    override def replyTo: ActorRef[ResponseMessage] = None.get
  }

  private case class DDataUpdateResponse(replyTo: ActorRef[ResponseMessage],
                                         committed: Int,
                                         response: UpdateResponse[PNCounter])
      extends RequestMessage

  def apply(entityId: String,
            replicator: ActorRef[Replicator.Command],
            committed: Int = 0,
            ready: Boolean = false): Behavior[RequestMessage] =
    Behaviors.withStash(100) { buffer =>
      Behaviors.setup { context =>
        implicit val timeout: Timeout = Timeout(10L, TimeUnit.SECONDS)

        implicit val node: SelfUniqueAddress =
          DistributedData(context.system).selfUniqueAddress

        val initialStock: Int = PublicEventsDirectory.mspProgram
          .get(entityId)
          .map(_.stock)
          .getOrElse(0)

        lazy val EntityKey: PNCounterKey = PNCounterKey(entityId)

        context.ask[Get[PNCounter], GetResponse[PNCounter]](
          replicator,
          askReplyTo => Get(EntityKey, ReadAll(timeout.duration), askReplyTo)) {
          case Success(rsp @ GetSuccess(_)) =>
            CommittedSeats(rsp.dataValue.getValue.intValue)
          case Success(_: NotFound[_]) =>
            CommittedSeats()
          case msg =>
            context.log.warn("Unexpected message [{}]", msg)
            CommittedSeats(initialStock + 1)
        }

        Behaviors.receiveMessage[RequestMessage] {

          case CommittedSeats(seats) =>
            buffer.unstashAll(apply(entityId, replicator, seats, ready = true))

          case request if !ready =>
            buffer.stash(request)
            Behaviors.same

          case rq if initialStock == 0 || initialStock < committed =>
            rq.replyTo ! InvalidEvent
            Behaviors.same

          case PublicEventStock(replyTo) =>
            context.log.debug("COMMITTED [{}]", committed)
            replyTo ! AvailableStock(initialStock - committed,
                                     DateTime.now.toDateTimeISO.toString())
            Behaviors.same

          case SeatsReservation(seats, replyTo) =>
            context.log.debug("COMMITTED [{}]", committed)
            if (initialStock >= committed + seats) {
              context.ask[Update[PNCounter], UpdateResponse[PNCounter]](
                replicator,
                askReplyTo =>
                  Update(EntityKey,
                         PNCounter.empty,
                         WriteAll(timeout.duration),
                         askReplyTo)(_ :+ seats)
              ) {
                case Success(rsp) =>
                  DDataUpdateResponse(replyTo, committed + seats, rsp)
                case msg =>
                  context.log.warn("Unexpected message [{}]", msg)
                  CommittedSeats(initialStock + 1)
              }
            } else {
              replyTo ! InvalidReservation
            }
            Behaviors.same

          case DDataUpdateResponse(replyTo, committed, _: UpdateSuccess[_]) =>
            replyTo ! SuccessReservation(DateTime.now().getMillis,
                                         DateTime.now.toDateTimeISO.toString())
            apply(entityId, replicator, committed, ready)

          case _ =>
            Behaviors.same
        }
      }
    }
}
