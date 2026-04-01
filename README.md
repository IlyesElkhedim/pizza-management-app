# Pizza Management App

A distributed pizza management system built with Java, demonstrating a microservices-oriented architecture, asynchronous messaging, and application monitoring.

## Features

- **Distributed Architecture**: Modular system with separated client, server, and domain-specific services.
- **Asynchronous Messaging**: Utilizes RabbitMQ for reliable communication between services (e.g., dispatching pizza orders to Pizzaiolos).
- **Monitoring & Observability**: Fully integrated with Prometheus and Grafana for real-time monitoring, metrics export, and KPI dashboards.

## Project Structure

The repository is divided into several Maven modules:

- `client/`: Client application to execute predefined scenarios and interact with the server.
- `pizzas/`: Core domain logic for managing pizza orders, inventory, and lifecycle.
- `messaging/`: Messaging components and configurations for RabbitMQ integration (Publish/Subscribe, Fanout, Topic exchanges).
- `server/`: Main application server handling incoming requests.
- `base-processor/`, `context/`, `integration/`, `observer/`, `transaction/`, `web/`: Infrastructure, utilities, and cross-cutting concerns modules.

## Prerequisites

- **Java** (JDK 11 or higher recommended)
- **Maven** (for building the project)
- **Docker & Docker Compose** (for running RabbitMQ, Prometheus, and Grafana)

## Getting Started

### 1. Start Infrastructure Dependencies

Start RabbitMQ broker and the monitoring stack (Prometheus & Grafana) using Docker Compose:

```bash
docker-compose up -d
```

### 2. Build the Project

Compile and build all modules using Maven from the root directory:

```bash
mvn clean install
```

### 3. Run the Application

Start the main server, then run the client module to simulate operations and orders.
*(Refer to individual module documentation or execution scripts for specific run commands).*

## Monitoring & Management

Once the Docker infrastructure is running, you can access the following services:

- **Grafana Dashboard**: Monitor key metrics and pizzeria KPIs at `http://localhost:3000`
- **Prometheus**: View raw metrics at `http://localhost:9090`
- **RabbitMQ Management UI**: Inspect queues, exchanges, and messages at `http://localhost:15672`
