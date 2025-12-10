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

package org.apache.pekko.experiment

import org.apache.pekko.actor
import org.apache.pekko.actor.typed.scaladsl.{ActorContext, Behaviors}
import org.apache.pekko.actor.typed.{ActorRef, ActorSystem, Scheduler}
import org.apache.pekko.cluster.ddata.typed.scaladsl.{
  DistributedData,
  Replicator
}
import org.apache.pekko.cluster.sharding.typed.{
  ClusterShardingQuery,
  ShardingEnvelope
}
import org.apache.pekko.cluster.sharding.typed.scaladsl.{
  ClusterSharding,
  Entity
}
import org.apache.pekko.event.LoggingAdapter
import org.apache.pekko.http.scaladsl.Http
import org.apache.pekko.management.cluster.bootstrap.ClusterBootstrap
import org.apache.pekko.management.scaladsl.PekkoManagement
import org.apache.pekko.experiment.actor.PublicEventEntity.RequestMessage
import com.typesafe.config.ConfigFactory
import org.apache.pekko.experiment.actor.PublicEventEntity
import org.apache.pekko.experiment.http.API

import scala.concurrent.ExecutionContext

class HttpListener(interface: String, port: Int, context: ActorContext[Nothing])
    extends API {

  private val sharding: ClusterSharding = ClusterSharding(context.system)

  private val replicator: ActorRef[Replicator.Command] = DistributedData(
    context.system).replicator

  override val shardRegion: ActorRef[ShardingEnvelope[RequestMessage]] =
    sharding.init(
      Entity(PublicEventEntity.TypeKey)(
        createBehavior = entityContext =>
          PublicEventEntity(
            PublicEventsDirectory.idGenerator(entityContext.entityId),
            replicator: ActorRef[Replicator.Command]
        )))

  override val shardState: ActorRef[ClusterShardingQuery] = sharding.shardState

  private implicit lazy val innerSystem: actor.ActorSystem =
    context.system.classicSystem

  private implicit lazy val ec: ExecutionContext = innerSystem.dispatcher

  Http().
    newServerAt(interface, port).bind(routes)
    .foreach { binding =>
      context.system.log.info("Started Listener using [{}]", binding)
    }

  override protected def log: LoggingAdapter = innerSystem.log

  override protected implicit def scheduler: Scheduler =
    context.system.scheduler
}

object PublicEventsApp extends App {
  // For Local Deployment it can be provided
  private val interface = args.headOption.getOrElse("0.0.0.0")
  private val port = args.drop(1).headOption.map(_.toInt).getOrElse(8080)
  private val systemName = args.drop(2).headOption.getOrElse("public-events")
  ActorSystem[Nothing](
    Behaviors.setup[Nothing] { context =>
      // Starts the Listener
      new HttpListener(interface, port, context)
      // Starts Management
      PekkoManagement(context.system).start()
      // Init Cluster Bootstrap
      ClusterBootstrap(context.system).start()
      Behaviors.empty
    },
    systemName,
    args.headOption.fold(ConfigFactory.load()) { _ =>
      ConfigFactory
        .parseString(
          s"""
             |pekko.remote.artery.canonical.hostname="$interface"
             |pekko.management.http.hostname="$interface"
             |""".stripMargin
        )
        .withFallback(ConfigFactory.load())
    }
  )
}
