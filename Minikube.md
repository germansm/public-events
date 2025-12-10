[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)

----------------------------------------------

# Minikube

[Minikube](https://minikube.sigs.k8s.io/) is a technology that offers clusters typically consisting of a single node, suitable for Kubernetes testing and local application development.

After Minikube [installation](https://minikube.sigs.k8s.io/docs/start/), it is ready for execution:

## Start Minikube

Using the minikube **start** command a local kubernetes is created:

```bash
minikube start
```

Output Example:<br/>
![Docker Images](img/mk8s_start.gif)

The minikube **status** command enables the verification of the cluster's status:

```bash
minikube status
```

Output Example: <br/>
![Docker Images](img/mk8s_status.png)

>Engaging with Kubernetes is facilitated via a command-line tool called [kubectl](https://kubernetes.io/docs/reference/kubectl/).  The **kubectl** command communicates with the **Control Plane** of Kubernetes clusters through the designated API server to execute various actions, mostly centered on the administration of Kubernetes resources. Minikube encompasses the kubectl command (*minikube kubectl --* ...), which is preconfigured to interface with locally built clusters by default. Refer to [kubectl within minikube](https://minikube.sigs.k8s.io/docs/handbook/kubectl/) for further information.
----------------------------------------------

```bash
# List the existing nodes in Minikube cluster
minikube kubectl -- get nodes
```

Output Example: <br/>
![Docker Images](img/mk8s_nodes.png)

----------------------------------------------

```bash
# Display the Minikube cluster information
minikube kubectl -- cluster-info
```

Output Example: <br/>
![Docker Images](img/mk8s_cluster_info.png)

----------------------------------------------

```bash
# Enables Kubernetes Web Dashboards
minikube dashboard
```

Output Example: <br/>
![Docker Images](img/mk8s_dashboard.gif)

A web browser window / tab will be opened with the running dashboard:
![Docker Images](img/mk8s_dashboard.png)

## Deploy the Application

It is crucial to recognize that the Docker context operating in Minikube is not identical to that in your local environment.

You can access the minikube VM using the command **ssh**:

```bash
# Log into minikube VM
minikube ssh
```

Also the nodes can be checked using kubectl **describe** command:

```bash
# Describe the minikube node
minikube kubectl -- describe node minikube
```

Upon logging in, you can view the images accessible within the minikube Docker context:

```bash
docker images
```

![Docker Images](img/mk8s_docker_images.png)

Returning to the host (exiting the minikube VM), the minikube command **docker-env** offers valuable information:

```bash
minikube docker-env
export DOCKER_TLS_VERIFY="1"
export DOCKER_HOST="tcp://192.168.49.2:2376"
export DOCKER_CERT_PATH="~/.minikube/certs"
export MINIKUBE_ACTIVE_DOCKERD="minikube"

# To point your shell to minikube's docker-daemon, run:
# eval $(minikube -p minikube docker-env)
```

It is essential to (re)create the Docker image for the reference application in the Minikube Docker registry. To accomplish this, it is necessary to point the local environment to Minikube's Docker daemon:

```bash
# Point docker local context to the minikube docker context
eval $(minikube -p minikube docker-env)
# Publish the container image in the established docker context
sbt "Docker/publishLocal"
```

Kubernetes employs declarative configuration, wherein the desired state is specified in a configuration file.

This is an extract of the [mcluster.yaml file](k8s/mcluster.yaml):

```yaml
kind: Deployment
metadata:
  name: public-events-deployment
  namespace: experiment
spec:
  replicas: 3
  selector:
    matchLabels:
      # Pods Selector labels
      app: public-events
  template:
    metadata:
      labels:
        # Actor System Name
        app: public-events
    spec:
      containers:
        - name: public-events-container
          image: public-events:k8s
          imagePullPolicy: Never
          ...
```

Prior to submitting the specified configuration to the cluster, a **namespace** will be established to ensure consistency with the deployment object (deployment.metadata).

```bash
# Creates the 'experiment' namespace
minikube kubectl -- create namespace experiment

# Set the namespace 'experiment' in the current context
minikube kubectl -- config set-context $(minikube kubectl -- config current-context) --namespace=experiment

# Get the current context configuration
minikube kubectl -- config get-contexts $(minikube kubectl -- config current-context)
```

Output Example:

```text
CURRENT   NAME       CLUSTER    AUTHINFO   NAMESPACE
*         minikube   minikube   minikube   experiment
```

It is now time to submit the configuration included in the [YAML file](k8s/mcluster.yaml):

```bash
# -f: Path for the configuration file
minikube kubectl -- apply -f k8s/mcluster.yaml
```

Output Example:

```text
deployment.apps/public-events-deployment created
role.rbac.authorization.k8s.io/pod-reader created
rolebinding.rbac.authorization.k8s.io/read-pods created
service/public-events-service created
```

To check the status of the related objects the **kubeclt get** command could be used:

>From [kubernetes documentation](https://kubernetes.io/docs/reference/kubectl/#syntax): *Resource types are case-insensitive and you can specify the singular, plural, or abbreviated forms*

```bash
# List deployments
minikube kubectl -- get deployments &&

# List Pods
minikube kubectl -- get pods &&

# List Services
minikube kubectl -- get services
```

Output Example:

```text
# List deployments
NAME                       READY   UP-TO-DATE   AVAILABLE   AGE
public-events-deployment   3/3     3            3           15m

# List Pods
NAME                                        READY   STATUS    RESTARTS   AGE
public-events-deployment-686cc5dbb7-247bq   1/1     Running   0          15m
public-events-deployment-686cc5dbb7-f6rbb   1/1     Running   0          15m
public-events-deployment-686cc5dbb7-n7dxm   1/1     Running   0          15m

# List Services
NAME                    TYPE           CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
public-events-service   LoadBalancer   10.106.33.186   <pending>     8080:30353/TCP   15m
```

The Kubernetes dashboard can also be utilized to monitor the status of the deployment and associated objects:
![Docker Images](img/mk8s_dashboard_sts.png)

We are now prepared to engage with the deployed application. Since this is a local Kubernetes environment (Minikube), the included services do not offer an EXTERNAL-IP intended for interaction. Nevertheless, The kubectl **port-forward** command enables the forwarding of ports from the local workstation to services within the cluster.

```bash
minikube kubectl -- port-forward service/public-events-service 9999:8080
```

Output Example:

```text
Forwarding from 127.0.0.1:9999 -> 8080
Forwarding from [::1]:9999 -> 8080
...
```

The [warm-up.sh](warm-up.sh) shell script can be utilized to confirm the interaction with the deployed application:

```bash
# Deployed Application Interaction / Loopback interface 127.0.0.1, port 9999
sh warm-up.sh 127.0.0.1 9999

REACTIVE SUMMIT
{"reservationID":1765082185285,"timeStamp":"2025-12-07T04:36:25.285Z"}
LAMBDA WORLD
{"reservationID":1765082185320,"timeStamp":"2025-12-07T04:36:25.320Z"}
SCALA.IO
{"reservationID":1765082185364,"timeStamp":"2025-12-07T04:36:25.364Z"}
SCALE BY THE BAY
{"reservationID":1765082185402,"timeStamp":"2025-12-07T04:36:25.402Z"}
SCALA EXCHANGE
{"reservationID":1765082185444,"timeStamp":"2025-12-07T04:36:25.444Z"}
FUNCTIONAL CITY
{"reservationID":1765082185489,"timeStamp":"2025-12-07T04:36:25.489Z"}
SCALA RUANA
{"reservationID":1765082185534,"timeStamp":"2025-12-07T04:36:25.534Z"}
```

Alternatively, the minikube **service** command provides the address required to access a specified service:

```bash
minikube service public-events-service --namespace experiment
```

Output Example:

```text
┌────────────┬───────────────────────┬─────────────┬───────────────────────────┐
│ NAMESPACE  │         NAME          │ TARGET PORT │            URL            │
├────────────┼───────────────────────┼─────────────┼───────────────────────────┤
│ experiment │ public-events-service │ http/8080   │ http://192.168.49.2:30353 │
└────────────┴───────────────────────┴─────────────┴───────────────────────────┘
```

For this example, the [warm-up.sh](warm-up.sh) shell script may be poniet to **192.168.49.2** **30353**:

```bash
# Deployed Application Interaction / Minikube exposed address 192.168.49.2:30353
sh warm-up.sh 192.168.49.2 30353

REACTIVE SUMMIT
{"reservationID":1765082801781,"timeStamp":"2025-12-07T04:46:41.781Z"}
LAMBDA WORLD
{"reservationID":1765082801829,"timeStamp":"2025-12-07T04:46:41.829Z"}
SCALA.IO
{"reservationID":1765082801857,"timeStamp":"2025-12-07T04:46:41.857Z"}
SCALE BY THE BAY
{"reservationID":1765082801887,"timeStamp":"2025-12-07T04:46:41.887Z"}
SCALA EXCHANGE
{"reservationID":1765082801939,"timeStamp":"2025-12-07T04:46:41.939Z"}
FUNCTIONAL CITY
{"reservationID":1765082801974,"timeStamp":"2025-12-07T04:46:41.974Z"}
SCALA RUANA
{"reservationID":1765082802004,"timeStamp":"2025-12-07T04:46:42.005Z"}
```

## Final Steps

Upon completion of validating the deployed application, the deployment and associated resources may be removed by deleting the namespace:

```bash
# Removes the 'experiment' namespace
minikube kubectl -- delete namespace experiment
```

Finally, minikube can be halted and completely removed:

```bash
minikube stop
```

Output Example:

```text
✋  Stopping node "minikube"  ...
🛑  Powering off "minikube" via SSH ...
🛑  1 node stopped.
```

```bash
minikube delete
```

Output Example:

```text
🔥  Deleting "minikube" in docker ...
🔥  Deleting container "minikube" ...
🔥  Removing ~/.minikube/machines/minikube ...
💀  Removed all traces of the "minikube" cluster.
```

## References

* [Minikube Handbook](https://minikube.sigs.k8s.io/docs/handbook/)
* [Kind](https://kind.sigs.k8s.io/)

----------------------------------------------

[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)