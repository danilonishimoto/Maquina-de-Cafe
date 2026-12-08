#!/bin/zsh

unset DB_HOST DB_NAME DB_USERNAME
unset SPRING_DATASOURCE_URL
unset SPRING_DATASOURCE_USERNAME
unset SPRING_DATASOURCE_PASSWORD

set -a
source .env.local
set +a

mvn spring-boot:run