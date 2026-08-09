# Sistema Facturador Empresarial Multiplataforma (Monorepo)

Sistema integral de facturación e inventario diseñado con una arquitectura distribuida. Este repositorio (Monorepo) contiene el ecosistema completo del proyecto, dividiendo la lógica de negocio, el panel administrativo web y la aplicación móvil en sus respectivos módulos.

## Arquitectura del Sistema
![Diagrama de Arquitectura](./Arquitectura/ERDLogicDiagram.jpg)

## Estructura del Repositorio

Este monorepo está dividido en tres directorios principales:

*   [**`/backend`**](./Backend/Sistema_Vidrieria) - **Java Spring Boot:** API RESTful centralizada. Gestiona la lógica de facturación, inventario, control de accesos y persistencia de datos.
*   [**`/frontend-admin`**](./Frontend/Sistema_Vidrieria) - **Angular:** Panel de administración web para la gestión en tiempo real y visualización de datos.
*   [**`/mobile-app`**](./Flutter/facturador_multiplatform) - **Flutter:** (En desarrollo) Cliente móvil diseñado para el uso operativo e independiente de los usuarios.

## Tecnologías Principales
*   **Backend:** Java, Spring Boot, Spring Security (JWT), Oracle Database.
*   **Frontend:** Angular, TypeScript, HTML/CSS.
*   **Móvil:** Flutter, Dart.
*   **Diseño:** StarUML para modelado de arquitectura.
