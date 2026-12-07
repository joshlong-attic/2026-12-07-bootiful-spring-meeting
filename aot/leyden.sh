#!/usr/bin/env bash

AOT_DIR=target/aot



rm -rf extracted
rm -rf $AOT_DIR
rm -rf target

mvn -DskipTests -Pnative  clean package

cp target/*jar application.jar

java -Djarmode=tools -jar application.jar extract --destination $AOT_DIR

cd $AOT_DIR

java -XX:AOTCacheOutput=app.aot   -Dspring.aot.enabled=true -Dspring.context.exit=onRefresh -jar application.jar

rm -rf ../application.jar

java -XX:AOTCache=app.aot   -Dspring.aot.enabled=true -jar application.jar
