#!/usr/bin/env bash

INTF="${1:-127.0.0.1}"
PORT="${2:-8080}"

for event in "REACTIVE SUMMIT" "LAMBDA WORLD" "SCALA.IO" "SCALE BY THE BAY" "SCALA EXCHANGE" "FUNCTIONAL CITY" "SCALA RUANA";do
  echo $event
  curl -X 'POST' -w '\n' "http://${INTF}:${PORT}/reserveTickets?seats=1" -G --data-urlencode "event=$event" -H 'accept: application/json'
done 