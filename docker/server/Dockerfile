# Vanilife server image, built and pushed to ghcr.io/azisabanetwork/vanilife by .github/workflows/release.yml.
#
# Based on itzg/minecraft-server, so every option of that image (MEMORY, JVM_OPTS, ENV_VARIABLE_PREFIX, ...) still works.
# The image only holds the Paperclip jar and the plugins: the vanilla server is downloaded from Mojang and patched
# into /data on first start, so no Mojang code is redistributed.
#
# Build context layout (prepared by the release workflow):
#   vanilife-paperclip.jar   server jar from :folia-server:createPaperclipJar
#   plugins/                 Vanilife-*.jar from :plugins:distPlugins
#   configs/                 plugin-configs/ (BetterHud, BetterModel, ...) from :plugins:distConfigs
#
# On every start the image entrypoint
#   1. deletes /data/plugins/Vanilife-*.jar (REMOVE_OLD_MODS), so jars of the previous version do not linger
#   2. syncs /opt/vanilife/plugins and /opt/vanilife/configs into /data/plugins (COPY_PLUGINS_SRC); files edited on the
#      server after this image was built are kept. Set COPY_PLUGINS_SRC=/opt/vanilife/plugins to stop syncing configs.
#   3. runs the Paperclip jar with /data as the working directory
ARG BASE_IMAGE=itzg/minecraft-server:java25
FROM ${BASE_IMAGE}

ARG MC_VERSION
ARG VANILIFE_VERSION=local
ARG VCS_REF=unknown

LABEL org.opencontainers.image.title="Vanilife" \
      org.opencontainers.image.description="Vanilife (Folia fork) server with its plugins" \
      org.opencontainers.image.source="https://github.com/AzisabaNetwork/Vanilife" \
      org.opencontainers.image.version="${VANILIFE_VERSION}" \
      org.opencontainers.image.revision="${VCS_REF}"

COPY vanilife-paperclip.jar /opt/vanilife/vanilife-paperclip.jar
COPY plugins/ /opt/vanilife/plugins/
COPY configs/ /opt/vanilife/configs/

ENV TYPE=CUSTOM \
    CUSTOM_SERVER=/opt/vanilife/vanilife-paperclip.jar \
    VERSION=${MC_VERSION} \
    COPY_PLUGINS_SRC=/opt/vanilife/plugins,/opt/vanilife/configs \
    REMOVE_OLD_MODS=TRUE \
    REMOVE_OLD_MODS_INCLUDE=Vanilife-*.jar \
    REMOVE_OLD_MODS_DEPTH=1 \
    TZ=Asia/Tokyo \
    VANILIFE_VERSION=${VANILIFE_VERSION}
