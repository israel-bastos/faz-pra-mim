---
name: jpa-conventions
description: JPA entity, repository and schema conventions for this project. Use when creating or changing entities, repositories or anything affecting the database schema.
---

# JPA conventions

## Entities
- Name entity classes `<Name>Model` and map them to tables named `tb_<plural>` with `@Table(name = ...)`.
- Use mutable classes with a no-argument constructor, getters and setters.
- Use `UUID` primary keys with `@GeneratedValue(strategy = GenerationType.AUTO)`.
- Declare every `@Column` explicitly with `nullable` and `length`.
- Implement `Serializable`.

## Schema strategy
- JPA and PostgreSQL running in Docker are approved. The product tables use one PostgreSQL schema.
- Database structure must be created and changed through versioned migrations. The migration execution tool has not yet been selected; consult `docs/decisoes.md` and `docs/arquitetura.md` when setting up persistence.
- Keep entity mappings consistent with PostgreSQL and the migration files. Do not use Hibernate schema generation to update the database structure.
- Never edit a migration already applied to a shared or permanent environment; add a new migration for subsequent changes, including data transformations.

## Repositories
- Extend `JpaRepository` with the entity type and `UUID` ID, for example:

```java
public interface BookRepository extends JpaRepository<BookModel, UUID> {}
```

- Use derived queries for simple cases. Add `@Query` only when the derived method name would be unreadable.

