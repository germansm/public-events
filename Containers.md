[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)

----------------------------------------------

# Using Containers / Docker

To create containers operating the relevant application, [Docker](https://www.docker.com/) was selected among the available alternatives.

To execute the packed application, the following is required:

* **Kernel**: [Ubuntu](https://ubuntu.com/) Linux operating system is selected.
* **JVM**: [Eclipse-Temurin](https://adoptium.net/temurin/) has been chosen.
* The assembly file (über-JAR) created in the [Local Environment](Local.md) build section.
* Configuration files for logging & dicovery.

## Docker command-line interface (CLI)

The **docker** command becomes accessible on the base system upon the [installation of Docker](https://docs.docker.com/engine/install). This is the base command for the [Docker CLI](https://docs.docker.com/get-started/docker_cheatsheet.pdf), that lets you communicate with Docker containers and manage them.

## Dockerfile

A file named *Dockerfile* is necessary to package the application into an image.  Such file has a series of directives that Docker executes during the image construction process.

This is an extract of the [complete file](docker/Dockerfile):

```docker
# This container image is created using an eclipse-temurin image
FROM eclipse-temurin:11.0.29_7-jre-ubi9-minimal

# Creates the Work app directory 
RUN mkdir /opt/app

# Copy the required files
COPY target/scala-2.13/PublicEvents-assembly-0.0.1.jar /opt/app/lib/
COPY /docker/node.sh /opt/app/
...

# Establish the node.sh shell script as entry point for container execution.
ENTRYPOINT ["/opt/app/node.sh"]
```

To create the docker image the **build** command must executed indicating the *Dockerfile* path:

```bash
# -t: public-events:local as Tag for the image
# -f: docker/Dockerfile as path for the creation file
docker build -t public-events:local -f docker/Dockerfile .
```

We can check the created image in the docker registry using the **images** command:

```bash
docker images
```

Output Example:<br/>
![Docker Images](img/images.png)

## Running the Container

Upon the availability of the container image in the Docker registry, we are prepared to execute it:

```bash
# -d: Run container in background (detach)
# -p: Publish a container's port(s) to the host
# (redirect port 8080 from container to 8888 on the host)
# --name: Assign a name to the container
docker run -d -p 8888:8080 --name PublicEvents public-events:local
```

The [warm-up.sh](warm-up.sh) shell script may be employed to verify the interaction with the container during execution:

```bash
# Container Execution / Loopback interface 127.0.0.1, port 8888
sh warm-up.sh 127.0.0.1 8888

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

The container logs can be accessed via the docker **logs** command:

```bash
docker logs PublicEvents
```

The running container can be stopped when it is not necessary:

```bash
docker stop PublicEvents
```

It is possible start again the existing conatiner, when it is required:

```bash
docker start PublicEvents
```

## Composing Container

The constructed container is suitable for development purposes and executing local instances of the program.

In certain circumstances, it is necessary to establish numerous containers to completely support the operational application (web server, database, etc.). There is a tool that names [docker-compose](https://docs.docker.com/compose/), that is a compact container orchestrator useful for local testing/execution.

Docker compose uses [.yaml files](docker/docker-compose.yaml), that includes [syntax](https://docs.docker.com/reference/compose-file/) for multiple [services](https://docs.docker.com/reference/compose-file/services/):

```YAML
services:
  apiServer:
    image: public-events:local
    ports:
      - "8888:8080"
  
  db:
    image: mysql
    restart: always
    environment:
      MYSQL_ROOT_PASSWORD: example
  ...      
```

To launch the containers composition, docker **compose up** command take place:

```bash
# -f: Compose configuration files path 
docker compose -f docker/docker-compose.yaml up
```

The docker **compose down** command can be utilized to eliminate the composed containers and their related resources.

```bash
# -f: Compose configuration files path 
docker compose -f docker/docker-compose.yaml down
```

## Preparing the Container for Orchestration

The used [Dockerfile](docker/Dockerfile) allows to create two variants of the container image, about the discovery mechanism among cluster nodes:

1. seed-nodes (**default**)
2. kubernetes-api

To create a docker image able to run seamless in Kubernetes, the argument **env=k8s** need to be passed to the **build** procedure:

To construct a Docker image that operates seamlessly with Kubernetes, the option **env=k8s** must be provided during the **build** process:

```bash
# -t: public-events:k8s as Tag for the image
# -f: docker/Dockerfile as path for the creation file
# --build-arg: Build-time variable env set to k8s
docker build -t public-events:k8s -f docker/Dockerfile --build-arg env=k8s .
```

The supplied [Dockerfile](docker/Dockerfile) is a fundamental example intended to elucidate the functionality of Docker directives.

Typically, in professional development environments, Dockerfiles are not constructed manually but are generated using plugins within build tools that ensure consistency, compatibility, and the avoidance of artifact conflicts. These tools incorporate best practices in their definitions—such as specifying execution users, file permissions, and other configurations—and often include performance optimizations.

In our case, the [Docker Plugin](https://sbt-native-packager.readthedocs.io/en/stable/formats/docker.html) of [SBT Native Packager](https://sbt-native-packager.readthedocs.io/en/stable/index.html) available for [SBT](https://www.scala-sbt.org/) will simplify the docker image geration:

```bash
sbt "Docker/publishLocal"
```

Output Example:

```text
...
[info] #17 exporting to image
[info] #17 exporting layers done
[info] #17 writing image sha256:c9320cb9967514370e584e92a1ce2cae47ee6c704d2886c0a36f2ce46fd7ba3f done
[info] #17 naming to docker.io/library/public-events:k8s done
[info] #17 naming to docker.io/library/public-events:latest done
[info] #17 DONE 0.0s
[info] Built image public-events with tags [k8s, latest]
...
```

To verify that the new image is indeed there in the Docker registry, we may use the docker **images** command:

```bash
docker images
```

Output Example:<br>
![Docker Images](img/images2.png)

## References

* [Docker Engine](https://docs.docker.com/engine/)
* [SBT Native Packager](https://sbt-native-packager.readthedocs.io/en/stable/index.html)
* [Docker Plugin](https://sbt-native-packager.readthedocs.io/en/stable/formats/docker.html)
* [Podman](https://podman.io/)
* [LXC](https://linuxcontainers.org/)

----------------------------------------------

[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)