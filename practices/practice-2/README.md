# lecture1

Spring Boot app with `dev` (default) and `test` profiles.

```bash
./mvnw clean package
java -jar target/lecture1-0.0.1-SNAPSHOT.jar                              # dev, port 8080
java -jar target/lecture1-0.0.1-SNAPSHOT.jar --spring.profiles.active=test # test, port 8081
SERVER_PORT=9090 java -jar target/lecture1-0.0.1-SNAPSHOT.jar             # env var override
```

`GET /config` returns the bound `app.*` properties (`AppProperties`), so you can see which profile is active.
