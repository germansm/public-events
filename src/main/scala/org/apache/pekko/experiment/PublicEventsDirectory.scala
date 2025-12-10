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

import com.typesafe.config.{Config, ConfigFactory}

import scala.util.{Failure, Success, Try}
import scala.jdk.CollectionConverters._

object PublicEventsDirectory {

  private type PublicEventID = String

  case object PublicEvent {
    def apply(config: Config): PublicEvent = PublicEvent(
      config.getString("name"),
      config.getString("location"),
      config.getString("date"),
      config.getInt("stock"),
      config.getDouble("price")
    )
  }

  case class PublicEvent(name: String,
                         location: String,
                         date: String,
                         stock: Int,
                         price: Double)

  lazy val mspProgram: Map[PublicEventID, PublicEvent] = {
    Try {
      val config: Config = ConfigFactory.load()
      config
        .getConfigList("publicEvents.program")
        .asScala
        .map(PublicEvent(_))
        .map(e => (idGenerator(e.name), e))
    } match {
      case Success(events) =>
        events.toMap
      case Failure(th) =>
        th.printStackTrace()
        Map.empty
    }
  }
  lazy val idGenerator: String => String = _.hashCode.toString
}
