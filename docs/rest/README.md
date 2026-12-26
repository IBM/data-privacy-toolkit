[Documentation](../README.md) › REST service and web UI

# REST service and web UI

> **Example code, not for production use.** The REST API and the web UI are a
> demonstration of how the toolkit's functionality can be exposed over HTTP.
> The API has no authentication and no authorization: anyone who can reach the
> port can call every endpoint and receive the protected data. For anything
> beyond a local demo, use the [Java library](../api/README.md) in your own
> application and add the controls your environment requires.

## Running the demo

From source, with Java 21 and the library built first:

```bash
cd library && ./gradlew publishToMavenLocal
cd ../rest && ./gradlew bootRun
```

The service listens on `127.0.0.1:8080`, so it is reachable from the local
machine only; the environment variables `SERVER_ADDRESS` and `SERVER_PORT`
change that. Binding to a non-loopback address exposes an unauthenticated API
to the network.

As a container image, built from the repository root — no local Java or Node
is needed, the image builds the web UI, the library and the service itself:

```bash
docker build -f rest/Dockerfile -t dpt-rest .
```

and run it hardened, publishing the port on the host loopback interface only:

```bash
docker run --rm -e SERVER_ADDRESS=0.0.0.0 -p 127.0.0.1:8080:8080 \
  --read-only --tmpfs /tmp:rw,noexec,nosuid,size=64m \
  --cap-drop=ALL --security-opt=no-new-privileges \
  --memory=1g --pids-limit=256 dpt-rest
```

The image runs as an unprivileged user and its health check verifies that the
application answers HTTP, not only that the port accepts connections. Open
`http://127.0.0.1:8080/` for the web UI.

## A walkthrough of the demo

The web UI walks the data protection workflow from start to end. With the
sample data sets it offers, every step works out of the box:

1. **Load a data set.** Pick one of the samples, like `simple.csv` with its
   names, e-mail addresses and phone numbers.
2. **Identify.** The type of every column is identified — names, phone
   numbers, e-mail addresses and so on — and can be corrected by hand.
3. **Find privacy vulnerabilities.** Choose an algorithm and a `k`, and the
   combinations of columns that put individuals at risk of re-identification
   are highlighted.
4. **Protect.** Mask the direct identifiers, choosing a masking provider per
   column.
5. **Anonymize.** Generalize the quasi-identifiers with OLA or Mondrian, under
   a `k`-anonymity constraint and a suppression budget.
6. **Explore.** For every pair of `k` and maximum suppression, the chart shows
   the information loss and the re-identification risk, to choose the
   parameters that fit the use case.

The [UI smoke suite](https://github.com/IBM/data-privacy-toolkit/tree/main/rest/ui-smoke)
of the repository drives exactly this workflow with a headless browser on
every pull request: its scenarios are the executable version of this
walkthrough, and the screenshots it keeps show what every page looks like.

## Where the details are

The [endpoint reference](endpoints.md) documents every endpoint of the
service: what it takes, what it answers, and how it rejects a bad request. The
[module](https://github.com/IBM/data-privacy-toolkit/tree/main/rest) documents
how to run the UI smoke suite locally.
