FROM ubuntu:22.04
RUN apt-get update && apt-get install -y --no-install-recommends socat zlib1g \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /opt/coeiroink
COPY --chmod=755 entrypoint.sh /usr/local/bin/coeiroink-dev
ENV HOME=/tmp
USER 10001:10001
ENTRYPOINT ["/usr/local/bin/coeiroink-dev"]
