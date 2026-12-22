# Environment

This document describes the environment variables and infrastructure configuration used when
building, publishing, and running MCEconomy. Runtime plugin behavior is configured through
`config.yml` (see the [`README.md`](../README.md)); the variables below cover the
build and the optional external databases.

## Build and publish variables

Building needs a GitHub token with the `read:packages` scope: the MCLibs libraries come from
GitHub Packages, which asks for a login even for public packages. Publishing the `api`, `common`,
and `bukkit` libraries needs `write:packages`:

```bash
export GITHUB_ACTOR=your_github_username
export GITHUB_TOKEN=your_github_token
```

## External database examples

SQLite is the default and needs no external service. The examples below start a database only
when MySQL, PostgreSQL, or MongoDB is selected as `database.type`. Replace the placeholder
credentials and keep them out of version control.

```yaml
# docker-compose.yml — optional database services for MCEconomy.
services:
  mysql:
    image: mysql:8
    environment:
      MYSQL_DATABASE: mceconomy
      MYSQL_USER: your_mysql_user
      MYSQL_PASSWORD: your_mysql_password
      MYSQL_ROOT_PASSWORD: your_mysql_root_password
    ports:
      - "3306:3306"

  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: mceconomy
      POSTGRES_USER: your_postgres_user
      POSTGRES_PASSWORD: your_postgres_password
    ports:
      - "5432:5432"

  mongodb:
    image: mongo:7
    # Balance changes use transactions, which need a replica set. Start it once with:
    #   docker compose exec mongodb mongosh --eval \
    #     'rs.initiate({_id: "rs0", members: [{_id: 0, host: "localhost:27017"}]})'
    command: ["--replSet", "rs0", "--bind_ip_all"]
    environment:
      MONGO_INITDB_DATABASE: mceconomy
    ports:
      - "27017:27017"
```

The matching connection details are set in the `database` section of
`config.yml`, not through environment variables. For MongoDB, use
`mongodb://localhost:27017/?replicaSet=rs0` as `database.mongodb.uri`.
