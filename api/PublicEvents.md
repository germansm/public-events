# Public Events API



## 🌍 Base URL


| URL | Description |
|-----|-------------|
| http://127.0.0.1:8080 |  |
| http://127.0.0.2:8080 |  |
| http://127.0.0.3:8080 |  |


# 🛠️ APIs

## GET `/stats`

> ****

Retrieve Shards Allocation by Node





### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Shards by Node List | array
 |
## GET `/status`

> ****

Retrieve Events Allocation by Shard





### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Entities by Shard List | array
 |
## GET `/upcomingEvents`

> ****

Retrieve Events Allocation by Shard





### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Upcoming Events List | object| Field | Type | Description |
|-------|------|-------------|
| program | array |  |
| timeStamp | string |  |

 |
## GET `/ticketsStock`

> ****

Query the available stock for the indicated event



### 🔗 Parameters

| Name | Type | Required | Description |
|------|------|----------|-------------|
| event | string |  |  |


### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Event Stock | object| Field | Type | Description |
|-------|------|-------------|
| stock | integer |  |
| timeStamp | string |  |

 |
| 418 | No Available Event |  |
## POST `/reserveTickets`

> ****

Request a reservation for the indicated event



### 🔗 Parameters

| Name | Type | Required | Description |
|------|------|----------|-------------|
| event | string |  |  |
| seats | integer |  |  |


### ✅ Responses

| Status Code | Description | Component |
|-------------|-------------|-----------|
| 200 | Event Stock | object| Field | Type | Description |
|-------|------|-------------|
| reservationID | integer |  |
| timeStamp | string |  |

 |
| 418 | No Available Event |  |
| 420 | Not enough seats |  |
