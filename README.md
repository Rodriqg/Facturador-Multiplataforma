# Sistema Facturador Empresarial Multiplataforma (Monorepo)

Sistema integral de facturación e inventario diseñado con una arquitectura distribuida. Este repositorio (Monorepo) contiene el ecosistema completo del proyecto, dividiendo la lógica de negocio, el panel administrativo web y la aplicación móvil en sus respectivos módulos.

## Arquitectura del Sistema
*<img width="610" height="908" alt="ERDLogicDiagram" src="https://github.com/user-attachments/assets/0802cdd0-88e3-4f26-ba60-491c6eb68ada" />*
![Diagrama de Arquitectura](./ruta-a-tu-imagen/arquitectura.png)

## Estructura del Repositorio

Este monorepo está dividido en tres directorios principales:

*   [**`/backend`**](./backend) - **Java Spring Boot:** API RESTful centralizada. Gestiona la lógica de facturación, inventario, control de accesos y persistencia de datos.
*   [**`/frontend-admin`**](./frontend-admin) - **Angular:** Panel de administración web para la gestión en tiempo real y visualización de datos.
*   [**`/mobile-app`**](./mobile-app) - **Flutter:** (En desarrollo) Cliente móvil diseñado para el uso operativo e independiente de los usuarios.

## Tecnologías Principales
*   **Backend:** Java, Spring Boot, Spring Security (JWT), Oracle Database.
*   **Frontend:** Angular, TypeScript, HTML/CSS.
*   **Móvil:** Flutter, Dart.
*   **Diseño:** StarUML para modelado de arquitectura.
