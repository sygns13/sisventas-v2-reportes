# Contexto adicional `caracterizacion` = sisventas-v2/caracterizacion (documento.go y versiones de T1).
FROM golang:1.26.12-alpine3.25 AS build
WORKDIR /w
RUN go mod init spike
COPY --from=caracterizacion internal/documento/documento.go documento/documento.go
COPY main.go .
RUN CGO_ENABLED=0 go build -o /comparar .

FROM alpine:3.23@sha256:469c9ea410b9215eaee7976ba6c0639039b444be8e5d638f7abbada189971eb2
RUN apk add --no-cache poppler-utils=25.12.0-r0 zbar imagemagick
COPY --from=build /comparar /comparar
USER 65532:65532
ENTRYPOINT ["/comparar"]
