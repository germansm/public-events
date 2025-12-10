[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)

----------------------------------------------

# Local Environment

The related application was developed utilizing [Apache Pekko](https://pekko.apache.org/) for [Scala Programming Language](https://pekko.apache.org/).

## Build

[SBT](https://www.scala-sbt.org/) is required to build the application:
```bash
sbt "clean:assembly"
```

As a result of the **assembly** task, the über-JAR will be created.
> target/scala-2.13/PublicEvents-assembly-0.0.1.jar

## Running

A shell script is provided to facilitate the local execution of the application.
> local/node.sh

The *interface* and the *port* for the HTTP binding must be provided in each node:

```bash
# Local Execution / Loopback interface 127.0.0.1
sh local/node.sh 127.0.0.1 8080
```

Additional nodes may be execution to be incorporated in the local cluster (Loopback interface in 127.0.0.0/8 range):

```bash
# Local Execution / Loopback interface 127.0.0.2
sh local/node.sh 127.0.0.2 8080
```

```bash
# Local Execution / Loopback interface 127.0.0.3
sh local/node.sh 127.0.0.3 8080
```

```bash
...
```

## Testing Interaction

Utilizing the [PublicEvents.yaml](api/PublicEvents.yaml), interactions with the executing nodes can be conducted to verify the application's functionality.

A [shell script](warm-up.sh) for warm-up the cluster in execution is also provided. The script produces a reservation for every existing **Public Event**.

```bash
# Local Execution / Default interface 127.0.0.1 // Default port 8080
sh warm-up.sh

REACTIVE SUMMIT
{"reservationID":1764931114241,"timeStamp":"2025-12-05T05:38:34.277-05:00"}
LAMBDA WORLD
{"reservationID":1764931114466,"timeStamp":"2025-12-05T05:38:34.466-05:00"}
SCALA.IO
{"reservationID":1764931114512,"timeStamp":"2025-12-05T05:38:34.512-05:00"}
SCALE BY THE BAY
{"reservationID":1764931114553,"timeStamp":"2025-12-05T05:38:34.553-05:00"}
SCALA EXCHANGE
{"reservationID":1764931114588,"timeStamp":"2025-12-05T05:38:34.588-05:00"}
FUNCTIONAL CITY
{"reservationID":1764931114637,"timeStamp":"2025-12-05T05:38:34.637-05:00"}
SCALA RUANA
{"reservationID":1764931114708,"timeStamp":"2025-12-05T05:38:34.708-05:00"}
```

## References

* [SBT](https://www.scala-sbt.org/)
* [sbt-assembly](https://github.com/sbt/sbt-assembly)

----------------------------------------------

[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)