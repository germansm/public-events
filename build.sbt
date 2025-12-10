organization := "org.apache.pekko.experiment"

scalaVersion := "2.13.18"

version := "0.0.1"

Compile / scalacOptions  ++= Seq(
  "-deprecation",
  "-feature",
  "-unchecked",
  "-Xlog-reflective-calls",
  "-Xlint"
)

Compile / javacOptions  ++= Seq("-Xlint:unchecked", "-Xlint:deprecation")

run / javaOptions  ++= Seq("-Xms128m", "-Xmx1024m")

lazy val PekkoVersion = "1.3.0"

lazy val PekkoHttpVersion = "1.3.0"

lazy val managementVersion = "1.1.1"

// Actors / Remote / Cluster Libs
lazy val pekkoLibs = Seq(
  "org.apache.pekko" %% "pekko-actor-typed" % PekkoVersion,
  "org.apache.pekko" %% "pekko-cluster-typed" % PekkoVersion,
  "org.apache.pekko" %% "pekko-cluster-sharding-typed" % PekkoVersion,
  "org.apache.pekko" %% "pekko-discovery" % PekkoVersion,
  "org.apache.pekko" %% "pekko-slf4j" % PekkoVersion,
  "ch.qos.logback" % "logback-classic" % "1.3.15"
)

// Http Libs
lazy val pekkoHttp = Seq(
  "org.apache.pekko" %% "pekko-http" % PekkoHttpVersion,
  "org.apache.pekko" %% "pekko-http-spray-json" % PekkoHttpVersion
)

// Management Libs
lazy val managementLibs = Seq(
  "org.apache.pekko" %% "pekko-management" % managementVersion,
   "org.apache.pekko" %% "pekko-management-cluster-http" % managementVersion,
   "org.apache.pekko" %% "pekko-management-cluster-bootstrap" % managementVersion,
  "org.apache.pekko" %% "pekko-discovery-kubernetes-api" % managementVersion
)

// Serializer Libs
lazy val serializationLibs = Seq(
  "org.apache.pekko" %% "pekko-serialization-jackson" % PekkoVersion
)

// Testing Libs
lazy val testingLibs = Seq(
  "org.scalatest" %% "scalatest" % "3.1.4" % Test
)

libraryDependencies += "joda-time" % "joda-time" % "2.14.0"

libraryDependencies ++= (
  pekkoLibs ++ pekkoHttp ++ managementLibs ++ serializationLibs ++ testingLibs
)

run / fork := true

Compile / mainClass := Some("org.apache.pekko.experiment.PublicEventsApp")

//run / mainClass := Some("org.apache.pekko.experiment.PublicEventsApp")

// disable parallel tests
Test / parallelExecution  := false

headerLicense := Some(HeaderLicense.ALv2("2025", "GSM"))

scalafmtOnCompile := true

lazy val `PublicEvents` = project
  .in(file("."))
  .enablePlugins(AutomateHeaderPlugin)

enablePlugins(JavaServerAppPackaging, DockerPlugin)

// Ports: Http, Management, Artery
dockerExposedPorts := Seq(8080, 8558, 25520)
dockerUpdateLatest := true
dockerUsername := sys.props.get("docker.username")
dockerRepository := sys.props.get("docker.registry")
dockerBaseImage := "eclipse-temurin:11.0.29_7-jre-ubi9-minimal"
Docker /packageName:= "public-events"
Docker / version:= "k8s"
assembly / mainClass := Some("org.apache.pekko.experiment.PublicEventsApp")

assembly / test := {}

assembly / assemblyMergeStrategy := {
  case "module-info.class" => MergeStrategy.last
  case "META-INF/versions/9/module-info.class" => MergeStrategy.last
  case x =>
    val oldStrategy = (assembly / assemblyMergeStrategy).value
    oldStrategy(x)
}
