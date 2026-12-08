#!/bin/zsh

unset DB_HOST DB_NAME DB_USERNAME DB_PASSWORD
unset SPRING_DATASOURCE_URL
unset SPRING_DATASOURCE_USERNAME
unset SPRING_DATASOURCE_PASSWORD

set -a
source .env.prod
set +a

mvn spring-boot:run