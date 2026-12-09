# Sync shared files

`syncSharedFilesFrom.sh <service>` copies the shared Scala packages of `<service>` (the repo containing your changes)
to the other repos that share them. The repos must be siblings of this one; the script can be run from any directory.

| Package        | Path                                         | Repos                                                                                                 |
|----------------|----------------------------------------------|-------------------------------------------------------------------------------------------------------|
| `registration` | `app/uk/gov/hmrc/agentregistration/shared`   | `agent-registration`, `agent-registration-frontend`, `agent-registration-risking`                     |
| `risking`      | `app/uk/gov/hmrc/agentriskingbackend/shared` | `agent-risking-backend`, `agent-risking-frontend`, `agent-registration-risking`                       |
| `common`       | `app/uk/gov/hmrc/common/shared`              | all repos                                                                                             |

Only the packages the service is a member of are synced. For each, the package directory in the other member repos is
deleted and replaced with the service's `*.scala` files. For example `agent-risking-frontend` copies `risking`
to `agent-risking-backend` and `agent-registration-risking`, and `common` to every other repo.

In IntelliJ, click the run icon next to a block below.

### agent-registration

```bash
./syncSharedFilesFrom.sh agent-registration
```

### agent-registration-frontend

```bash
./syncSharedFilesFrom.sh agent-registration-frontend
```

### agent-registration-risking

```bash
./syncSharedFilesFrom.sh agent-registration-risking
```

### agent-risking-backend

```bash
./syncSharedFilesFrom.sh agent-risking-backend
```

### agent-risking-frontend

```bash
./syncSharedFilesFrom.sh agent-risking-frontend
```
