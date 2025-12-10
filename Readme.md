[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)

----------------------------------------------

# Application Introduction

To explain the concepts around containers and Kubernetes, a fictional application for online reservations for public technology events in several places around the world.

## Public Events Program

| Name  | Location | Date | Stock | Price |
| ----  | -------- | ---- | ----- | ----- |
| REACTIVE SUMMIT | MONTREAL, QC, CANADA | 20 October  2026 - 24 October  2026 | 1500 | $ 120|
| LAMBDA WORLD | CÁDIZ, SPAIN | 25 October  2026 - 26 October  2026 | 800 | $ 140 |
| SCALA.IO | LYON, FRANCE |29 October  2026 - 31 October  2026 | 1300 | $ 180 |
| SCALE BY THE BAY | SAN FRANCISCO, CA, USA | 15 November  2026 - 17 November  2026 | 2000 | $ 120 |
| SCALA EXCHANGE | LONDON, UK | 13 December  2026 - 14 December  2026 | 1300 | $ 250 |
| FUNCTIONAL CITY  | BOGOTA, CUNDINAMARCA, COLOMBIA | 20 July  2026 - 22 July  2026 | 1200 | $ 100 |
| SCALA RUANA   | PAIPA, BOYACÁ, COLOMBIA | 07 August  2026 - 09 August  2026 | 1200 | $ 100 |

## Technical Details

This prototype implementation is founded on distributed systems that generate a cluster composed of multiple nodes:

* **Nodes** allow external traffic via an HTTP bindind (**Interface / Port**).
* Incoming requests are addressed to a **ShardRegion** actor running in each *node*.
* *ShardRegions* are identified by the **Address** attribute and can hold numerous **Shards**.
* *Shards* are identified by the **ShardId** attribute and can contain multiple **Entities**.
* In runtime each **Public Event of the Program** is an *Entity* (e.g., SCALA RUANA).

![Application ](img/app.png)

### References

* [Actor Model](https://en.wikipedia.org/wiki/Actor_model)
* [Apache Pekko](https://pekko.apache.org/)
* [What is an Actor?](https://pekko.apache.org/docs/pekko/current/general/actors.html)
* [Cluster Sharding](https://pekko.apache.org/docs/pekko/current/typed/cluster-sharding.html)

## 🛠️ Public Events APIs

[See YAML file](api/PublicEvents.yaml)

### GET `/stats`

> ****

Retrieve **Shards** Allocation by Node

#### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Shards by Node List | array |

Example:
```json
[
  {
    "Address": "pekko://public-events@127.0.0.1:25520",
    "Shards": [
      {
        "Entities": 1,
        "ShardId": "16"
      },
      {
        "Entities": 1,
        "ShardId": "60"
      }
    ]
  },
  {
    "Address": "pekko://public-events@127.0.0.3:25520",
    "Shards": [
      {
        "Entities": 1,
        "ShardId": "2"
      }
    ]
  }
]
```

### GET `/status`

> ****

Retrieve Events Allocation by Shard

#### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Entities by Shard List | array |

Example:
```json
[
  {
    "entityIds": [
      "SCALA EXCHANGE",
      "LAMBDA WORLD"
    ],
    "shardId": "25"
  },
  {
    "entityIds": [
      "SCALA RUANA"
    ],
    "shardId": "51"
  }
]
```

### GET `/upcomingEvents`

> ****

Retrieve Events Allocation by Shard

#### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Upcoming Events List | object |
| program | array |  |
| timeStamp | string |  |

Example:
```json
{
  "program": [    
    {
      "date": "20 July 2026 - 22 July 2026",
      "location": "BOGOTA, CUNDINAMARCA, COLOMBIA",
      "name": "FUNCTIONAL CITY",
      "price": 100,
      "stock": 1200
    },
    {
      "date": "13 December 2026 - 14 December 2026",
      "location": "LONDON, UK",
      "name": "SCALA EXCHANGE",
      "price": 250,
      "stock": 1300
    }
  ],
  "timeStamp": "2025-12-04T17:11:44.508-05:00"
}
```

### GET `/ticketsStock`

> ****

Query the available stock for the indicated event

#### 🔗 Parameters

| Name | Type | Required | Description |
|------|------|----------|-------------|
| event | string |  |  |

#### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Event Stock | object|
| stock | integer |  |
| timeStamp | string | |
| 418 | No Available Event |  |

Example:
```json
{
  "stock": 798,
  "timeStamp": "2025-12-04T17:15:34.558-05:00"
}
```

## POST `/reserveTickets`

> ****

Request a reservation for the indicated event

#### 🔗 Parameters

| Name | Type | Required | Description |
|------|------|----------|-------------|
| event | string |  | |
| seats | integer |  | |

#### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Event Stock | object|
| reservationID | integer |  |
| timeStamp | string |  |
| 418 | No Available Event |  |
| 420 | Not enough seats |  |

Example:
```json
{
  "reservationID": 1764886654882,
  "timeStamp": "2025-12-04T17:17:34.882-05:00"
}
```

----------------------------------------------

[App Intro](Readme.md) || [Local Environment](Local.md) || [Containers](Containers.md) || [Minikube](Minikube.md) || [GKE](GKE.md)