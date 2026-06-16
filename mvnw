#!/usr/bin/env sh
# Lightweight wrapper for training/demo environments. It delegates to local Maven.
# For production repositories, run: mvn -N wrapper:wrapper, then commit .mvn/wrapper/*.
exec mvn "$@"
