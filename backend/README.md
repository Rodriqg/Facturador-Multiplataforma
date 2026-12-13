# Backend E1

API Spring Boot para clientes y productos. Requiere Java 21 y Docker Desktop.

```powershell
docker compose up -d
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
Invoke-RestMethod http://localhost:8080/api/v1/productos
```

Variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT`. Copie `.env.example` y ajuste los valores locales; Spring Boot no carga `.env` de forma autom?tica.

La consulta externa DNI/RUC responde 503 mientras no se implemente el adaptador posterior a E3.
