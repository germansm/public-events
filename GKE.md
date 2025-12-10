[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)

----------------------------------------------

# Google Kubernetess Engine (GKE)

The procedure for installing and managing Kubernetes is considerably more intricate than merely utilizing its features. Fortunately, today many cloud providers offer managed Kubernetes services, streamlining the complexities of deployment and administration:

* **Google**: Google Kubernetes Engine ([GKE](https://cloud.google.com/kubernetes-engine))
* **Microsoft**: Azure Kubernetes Service ([AKS](https://azure.microsoft.com/en-us/products/kubernetes-service))
* **Amazon**: Amazon Elastic Kubernetes Service ([EKS](https://aws.amazon.com/eks/))
* ...

GKE is widely regarded as the first commercially accessible Kubernetes product, and its maturity and user-friendliness position it as a significant market contender. To use GKE following this repository instructions it is necessary:

1. [Setup a Google Cloud Account](https://console.cloud.google.com/freetrial). Once we have created the Google Cloud Account, we also need to establish a project:
![Docker Images](img/gke_console.png)

2. [Install the Google Cloud CLI](https://cloud.google.com/sdk/install) to facilitate the execution of Kubernetes cluster activities from command-line interfaces. Following the installation of the Google Cloud CLI, it must be initialized to authenticate the created account, configure the project, and optionally specify the [Compute Region and Zone](https://docs.cloud.google.com/compute/docs/regions-zones).

```bash
gcloud init
```

Output example:

```text
The Google Cloud CLI is configured and ready to use!

* Commands that require authentication will use 🔥🔥🔥🔥🔥🔥🔥@gmail.com by default
* Commands will reference project `project-🔥🔥🔥🔥🔥🔥-🔥🔥🔥🔥-🔥🔥🔥-🔥🔥🔥` by default
* Compute Engine commands will use region `us-west1` by default
* Compute Engine commands will use zone `us-west1-a` by default
...
```

# Creation of a Kubernetes Cluster

It is possible to create a kubernetes cluster via **gcloud** through the **container** command:

```bash
# Request to create  a cluster 'experiment' with two nodes
gcloud container clusters create experiment --num-nodes 2
```

Output Example:

```text
...
kubeconfig entry generated for experiment.
NAME        LOCATION    MASTER_VERSION      MASTER_IP      MACHINE_TYPE  NODE_VERSION        NUM_NODES  STATUS   STACK_TYPE
experiment  us-west1-a  1.33.5-gke.1308000  34.168.222.67  e2-medium     1.33.5-gke.1308000  2          RUNNING  IPV4
...
```

The created nodes ([GCE VMs](https://cloud.google.com/products/compute) / IaaS) due to the 'experiment' cluster creation can be listed:

```bash
# Request to create  a cluster 'experiment' with two nodes
gcloud compute instances list
```

Output Example:

```text
NAME                                       ZONE        MACHINE_TYPE  PREEMPTIBLE  INTERNAL_IP  EXTERNAL_IP      STATUS
gke-experiment-default-pool-f0ee246d-0xz3  us-west1-a  e2-medium                  10.138.0.11  136.117.197.111  RUNNING
gke-experiment-default-pool-f0ee246d-rb7s  us-west1-a  e2-medium                  10.138.0.10  35.233.138.128   RUNNING
```

We are able to log into the nodes (VMs) using the command **ssh**:

```bash
gcloud compute ssh gke-experiment-default-pool-f0ee246d-0xz3
```

> The Kubernetes command-line interface, kubectl, can be installed [stand-alone](https://kubernetes.io/docs/tasks/tools/). Additionally, **gcloud** is capable of installing a stand-alone version of **kubectl**.

```bash
# Display the cluster information
kubectl cluster-info

# List the existing nodes in the cluster
kubectl get nodes

# Describe a cluster node
kubectl describe node gke-experiment-default-pool-f0ee246d-0xz3
```

Transitioning between Kubernetes clusters is achievable with kubectl contexts, which are defined sets of connection parameters.

```bash
#List the defined kubectl contexts
kubectl config get-contexts
```

Output Example:

|CURRENT|NAME|CLUSTER|AUTHINFO|NAMESPACE|
| --- | --- | --- |--- | --- |
| * | gke_project-348b320f-90ce-43e2-999_us-west1-a_experiment | gke_project-348b320f-90ce-43e2-999_us-west1-a_experiment | gke_project-348b320f-90ce-43e2-999_us-west1-a_experiment | |
| minikube | minikube | minikube | default | experiment |

```bash
#Switch to minikube context
kubectl config use-context minikube

#Switch to the previous context
kubectl config use-context gke_project-348b320f-90ce-43e2-999_us-west1-a_experiment
```

## Deploy the Application

The Docker image generated for the reference application (public-events:k8s) is exclusively accessible within the local environment and is not appropriate for deployment on Kubernetes clusters in public cloud settings. We need to establish a Docker images registry accessible from GKE, and for this purpose, [Docker Hub](https://hub.docker.com/) will be utilized.

Following the establishment of a Docker Hub account, it is necessary to log into the docker images registry:

```bash
docker login
```

Docker Hub images use **Tags** to full specify who is the publisher, what is the repository that contains the image and finally the associated version.
> Example convention: **PUBLISHER/REPOSITORY:TAG_VERSION**

With that in mind, we must execute some commands to publish the container image:

```bash
#Tags local container image 'public-events:k8s' with the Docker Hub meaningful tag 'germansm007/public-events:k8s'
docker tag public-events:k8s germansm007/public-events:k8s

#Pushes the container image into Docker Hub 
docker push germansm007/public-events:k8s
```

Consequently, the local image (public-events:k8s) was uploaded to Docker Hub and is available for public retrieval (in this case).

```bash
docker pull germansm007/public-events:k8s
```

![Docker Images](img/dockerhub_image.png)

This is an excerpt from the [cluster.yaml](k8s/cluster.yaml) file, featuring minor modifications about the public image and removing of its the pull policy:

```yaml
kind: Deployment
metadata:
  name: public-events-deployment
  namespace: experiment
spec:
  replicas: 2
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
          image: germansm007/public-events:k8s
          ...
```

Once more time, prior to submitting the specified configuration to the cluster, the 'experiment' **namespace** will be established.

```bash
# Creates the 'experiment' namespace
kubectl create namespace experiment

# Set the namespace 'experiment' in the current context
kubectl config set-context $(kubectl config current-context) --namespace=experiment

# Get the current context configuration
kubectl config get-contexts $(kubectl config current-context)
```

Let us proceed with submitting the configuration outlined in the [YAML file](k8s/cluster.yaml) file:

```bash
# -f: Path for the configuration file
kubectl apply -f k8s/cluster.yaml
```

Output Example:

```text
deployment.apps/public-events-deployment created
role.rbac.authorization.k8s.io/pod-reader created
rolebinding.rbac.authorization.k8s.io/read-pods created
service/public-events-service created
```

To check the status of the related objects the **kubeclt get** command could be used:

```bash
# List deployments
kubectl get deployments &&

# List Pods
kubectl get pods &&

# List Services
kubectl get services
```

Output Example:

```text
# List deployments
NAME                       READY   UP-TO-DATE   AVAILABLE   AGE
public-events-deployment   2/2     2            2           2m34s

# List Pods
NAME                                        READY   STATUS    RESTARTS   AGE
public-events-deployment-8559977-8f82g   1/1     Running   0          2m56s
public-events-deployment-8559977-nvhqg   1/1     Running   0          2m56s

# List Services
NAME                    TYPE           CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
public-events-service   LoadBalancer   34.118.235.78   34.105.93.4   8080:32045/TCP   18m
```

The [warm-up.sh](warm-up.sh) shell script can be utilized to confirm the interaction with the deployed application:

```bash
# Deployed Application Interaction / Service External IP 34.105.93.4, port 8080
sh warm-up.sh 34.105.93.4 8080

REACTIVE SUMMIT
{"reservationID":1765347129229,"timeStamp":"2025-12-10T06:12:09.272Z"}
LAMBDA WORLD
{"reservationID":1765347130010,"timeStamp":"2025-12-10T06:12:10.050Z"}
SCALA.IO
{"reservationID":1765347130402,"timeStamp":"2025-12-10T06:12:10.402Z"}
SCALE BY THE BAY
{"reservationID":1765347130944,"timeStamp":"2025-12-10T06:12:10.944Z"}
SCALA EXCHANGE
{"reservationID":1765347131311,"timeStamp":"2025-12-10T06:12:11.311Z"}
FUNCTIONAL CITY
{"reservationID":1765347131649,"timeStamp":"2025-12-10T06:12:11.649Z"}
SCALA RUANA
{"reservationID":1765347132006,"timeStamp":"2025-12-10T06:12:12.006Z"}
```

## References

* [Google Kubernetes Engine](https://cloud.google.com/kubernetes-engine)
* [Azure Kubernetes Service](https://azure.microsoft.com/en-us/products/kubernetes-service)
* [Amazon Elastic Kubernetes Service](https://aws.amazon.com/eks/)
* [Docker Hub](https://hub.docker.com/)

----------------------------------------------

[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)