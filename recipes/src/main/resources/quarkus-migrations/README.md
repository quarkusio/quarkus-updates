# Optional migrations

Unlike the recipes of `quarkus-updates/`, the migrations in this directory are **never applied by a regular
`quarkus update`**. They only run when the user explicitly asks for them, for instance when moving to an alternative API
that is not required to upgrade Quarkus:

```
quarkus update --list-migrations
quarkus update --migration <id>
```

See the [Contributing guide](../../../../../CONTRIBUTING.md#writing-an-optional-migration) for how to write one.

Do not move or copy migrations to `quarkus-updates/`: older versions of the Quarkus tooling would apply them
automatically during an update.
