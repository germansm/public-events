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

package org.apache.pekko.experiment.http

import java.util.concurrent.TimeUnit
import org.apache.pekko.actor.typed.{ActorRef, Scheduler}
import org.apache.pekko.actor.typed.scaladsl.AskPattern.Askable
import org.apache.pekko.cluster.sharding.ShardRegion.{ClusterShardingStats, CurrentShardRegionState}
import org.apache.pekko.cluster.sharding.typed.{ClusterShardingQuery, GetClusterShardingStats, GetShardRegionState, ShardingEnvelope}
import org.apache.pekko.event.LoggingAdapter
import org.apache.pekko.experiment.PublicEventsDirectory
import org.apache.pekko.http.scaladsl.model.StatusCodes
import org.apache.pekko.http.scaladsl.server.Directives._
import org.apache.pekko.http.scaladsl.server.{Route, StandardRoute}
import org.apache.pekko.util.Timeout
import org.apache.pekko.experiment.actor.PublicEventEntity.{AvailableStock, EventsProgram, InvalidEvent, InvalidReservation, PublicEventStock, RequestMessage, ResponseMessage, SeatsReservation, SuccessReservation}

import scala.util.{Failure, Success}
import spray.json._
import org.apache.pekko.http.scaladsl.marshallers.sprayjson.SprayJsonSupport._
import org.apache.pekko.http.scaladsl.model.headers.RawHeader
import org.apache.pekko.experiment.PublicEventsDirectory.PublicEvent
import org.apache.pekko.experiment.actor.PublicEventEntity

trait MessageProtocols extends DefaultJsonProtocol {

  implicit val publicEventFormat: RootJsonFormat[PublicEvent] = jsonFormat5(
    PublicEvent.apply)

  implicit val eventsProgramFormat: RootJsonFormat[EventsProgram] = jsonFormat2(
    EventsProgram)

  implicit val successReservationFormat: RootJsonFormat[SuccessReservation] =
    jsonFormat2(SuccessReservation)

  implicit val availableStockFormat: RootJsonFormat[AvailableStock] =
    jsonFormat2(AvailableStock)
}

trait API extends MessageProtocols {

  type ResponseFunction = PartialFunction[Any, StandardRoute]

  protected def log: LoggingAdapter

  protected implicit def scheduler: Scheduler

  protected implicit val timeout: Timeout = Timeout(10L, TimeUnit.SECONDS)

  private lazy val program = EventsProgram(
    PublicEventsDirectory.mspProgram.values.toSeq)

  protected def shardRegion: ActorRef[ShardingEnvelope[RequestMessage]]

  protected def shardState: ActorRef[ClusterShardingQuery]

  private val commonResponse: ResponseFunction => ResponseFunction = {
    _.orElse({

      case InvalidReservation =>
        complete(StatusCodes.EnhanceYourCalm)

      case InvalidEvent =>
        complete(StatusCodes.ImATeapot)

      case whatever =>
        log.warning("Unexpected response [{}]", whatever)
        complete(StatusCodes.InternalServerError)
    })
  }

  private def requestAndThen(
      entityId: String,
      command: ActorRef[ResponseMessage] => RequestMessage)(
      responseFunction: => ResponseFunction): Route = {
    onComplete(shardRegion.ask[ResponseMessage](sdr =>
      ShardingEnvelope(entityId, command(sdr)))) {
      case Success(result) =>
        dummyCors(commonResponse(responseFunction)(result))
      case Failure(th) =>
        th.printStackTrace()
        complete(StatusCodes.InternalServerError)
    }
  }

  private def dummyCors: Route => Route = { route =>
    respondWithHeaders(
      RawHeader("Access-Control-Allow-Origin", "*"),
      RawHeader("Access-Control-Allow-Methods",
                "GET, POST, DELETE, PUT, PATCH, OPTIONS"),
      RawHeader("Access-Control-Allow-Headers",
                "Content-Type, api_key, Authorization"),
      RawHeader("Access-Control-Expose-Headers", "Content-Disposition")
    ) {
      route
    }
  }

  protected def routes: Route =
    path("status") {
      get {
        onComplete(shardState.ask[CurrentShardRegionState](replyTo =>
          GetShardRegionState(PublicEventEntity.TypeKey, replyTo))) {
          case Success(currentShardRegionState) =>
            dummyCors(complete(JsArray(currentShardRegionState.shards.map { s =>
              JsObject(("shardId", JsString(s.shardId)),
                       ("entityIds",
                        JsArray(s.entityIds.map(JsString(_)).toSeq: _*)))
            }.toSeq: _*)))

          case Failure(th) =>
            th.printStackTrace()
            complete(StatusCodes.InternalServerError)
        }
      }
    } ~
      path("stats") {
        get {
          onComplete(
            shardState.ask[ClusterShardingStats](replyTo =>
              GetClusterShardingStats(PublicEventEntity.TypeKey,
                                      timeout.duration,
                                      replyTo))) {
            case Success(clusterShardingStats) =>
              dummyCors(complete(JsArray(clusterShardingStats.regions.map {
                region =>
                  JsObject(
                    ("Address", JsString(region._1.toString)),
                    ("Shards", JsArray(region._2.stats.map { s =>
                      JsObject(("ShardId", JsString(s._1)),
                               ("Entities", JsNumber(s._2)))
                    }.toSeq: _*))
                  )
              }.toSeq: _*)))
            case Failure(th) =>
              th.printStackTrace()
              complete(StatusCodes.InternalServerError)
          }
        }
      } ~
      path("upcomingEvents") {
        dummyCors(get(complete(program.stamp)))
      } ~
      path("ticketsStock") {
        parameters("event") { event =>
          get {
            requestAndThen(event, PublicEventStock) {
              case stock: AvailableStock =>
                complete(stock)
            }
          }
        }
      } ~
      path("reserveTickets") {
        parameters("event", "seats".as[Int] ? 1) { (id, seats) =>
          post {
            requestAndThen(id, SeatsReservation(seats, _)) {
              case resp: SuccessReservation =>
                complete(resp)
            }
          }
        }
      }
}
