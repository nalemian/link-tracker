# Observability

Проект использует Prometheus pull: Prometheus периодически читает `/metrics` у сервисов, а Grafana строит графики по PromQL-запросам.

## Запуск

1. Запустить сервисы:

```bash
docker compose up -d
```

2. Открыть:

- Prometheus: <http://localhost:9090>
- Grafana: <http://localhost:3000> (`admin`, `admin`)
- Pushgateway: <http://localhost:9091>

Метрики:

- Scrapper: <http://localhost:8081/metrics>
- Bot: <http://localhost:8011/metrics>

## Метрики сервисов

Scrapper:

- `links_on_track` - количество ссылок в БД, поставленных на мониторинг, label: `tracked_source`.
- `request_duration_ms_bucket/count/sum` - длительность операций Scrapper в миллисекундах, labels: `scope`, `scope_type`.
- `api_requests_total` - количество запросов к Scrapper API, label: `source`.

Bot:

- `telegram_bot_requests_total` - количество входящих сообщений к боту.
- `command_requests_total` - количество обработанных команд, labels: `command`, `request_type`.
- `command_duration_ms_bucket/count/sum` - длительность обработки команд в миллисекундах, labels: `scope`, `scope_type`.
- `sent_notification_total` - количество отправленных уведомлений.

Также используются метрики:

- `http_server_requests_seconds_*` - RED-метрики.
- `jvm_memory_used_bytes` - использование JVM memory.

## Dashboards

Grafana автоматически загружает JSON-дашборды:

- `infra/grafana/dashboards/red-metrics.json`
- `infra/grafana/dashboards/business-metrics.json`

Подключение Grafana к Prometheus настроено в `infra/grafana/datasources/prometheus.yaml`.

Автоматическая загрузка дашбордов настроена в `infra/grafana/dashboard-provider.yaml`.

Prometheus забирает метрики у приложений по настройкам из `infra/prometheus/prometheus.yaml`.

RAM alert настроен в `infra/grafana/alerting/ram-alert.yaml`.

## PromQL

RED-дашборд:

1. Скорость HTTP-запросов.

```promql
sum by (method, status) (rate(http_server_requests_seconds_count{application=~"$application", instance!=""}[1m]))
```

2. Скорость ошибочных HTTP-запросов со статусами 4xx/5xx.

```promql
sum by (status) (rate(http_server_requests_seconds_count{application=~"$application", status=~"4..|5..", instance!=""}[1m])) or vector(0)
```

3. p50, p95, p99 времени обработки HTTP-запросов.

```promql
histogram_quantile(0.50, sum by (le) (rate(http_server_requests_seconds_bucket{application=~"$application", instance!=""}[5m])))
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{application=~"$application", instance!=""}[5m])))
histogram_quantile(0.99, sum by (le) (rate(http_server_requests_seconds_bucket{application=~"$application", instance!=""}[5m])))
```

4. Использование памяти JVM.

```promql
sum by (area) (jvm_memory_used_bytes{application=~"$application", instance!=""}) / 1000 / 1000
```

Бизнес-дашборд:

1. Количество пользовательских сообщений в секунду.

```promql
sum(rate(telegram_bot_requests_total{application=~"$app_type", instance!=""}[1m]))
```

2. Количество активных ссылок на мониторинге.

```promql
max by (tracked_source) (links_on_track{application=~"$app_type", instance!=""})
```

3. p50, p95, p99 времени одной scrape-операции Scrapper.

```promql
histogram_quantile(0.50, sum by (le, scope_type) (request_duration_ms_bucket{application=~"$app_type", scope="external_source", instance!=""}))
histogram_quantile(0.95, sum by (le, scope_type) (request_duration_ms_bucket{application=~"$app_type", scope="external_source", instance!=""}))
histogram_quantile(0.99, sum by (le, scope_type) (request_duration_ms_bucket{application=~"$app_type", scope="external_source", instance!=""}))
```

4. p50, p95, p99 времени обработки команд в Bot.

```promql
histogram_quantile(0.50, sum by (le, scope_type) (command_duration_ms_bucket{application=~"$app_type", instance!=""}))
histogram_quantile(0.95, sum by (le, scope_type) (command_duration_ms_bucket{application=~"$app_type", instance!=""}))
histogram_quantile(0.99, sum by (le, scope_type) (command_duration_ms_bucket{application=~"$app_type", instance!=""}))
```

5. Количество запросов к боту.

```promql
sum by (command, request_type) (command_requests_total{application=~"$app_type", instance!=""})
```

6. Количество отправленных уведомлений.

```promql
sum(sent_notification_total{application=~"$app_type", instance!=""})
```

Алерт:

Запрос для RAM alert. Алерт срабатывает, когда heap memory больше 500 MB.

```promql
sum by (application) (jvm_memory_used_bytes{area="heap", instance!=""})
```

