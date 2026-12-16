package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  @Override
  public List<Warehouse> getAll() {
    return list("archivedAt is null").stream().map(DbWarehouse::toWarehouse).toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    var entity = new DbWarehouse();
    entity.businessUnitCode = warehouse.businessUnitCode;
    entity.location = warehouse.location;
    entity.capacity = warehouse.capacity;
    entity.stock = warehouse.stock;
    entity.createdAt = warehouse.createdAt;
    entity.archivedAt = warehouse.archivedAt;
    persist(entity);
    warehouse.id = entity.id;
  }

  @Override
  public void update(Warehouse warehouse) {
    var entity = findActiveEntityByBusinessUnitCode(warehouse.businessUnitCode);
    if (entity != null) {
      entity.location = warehouse.location;
      entity.capacity = warehouse.capacity;
      entity.stock = warehouse.stock;
      entity.archivedAt = warehouse.archivedAt;
    }
  }

  @Override
  public void remove(Warehouse warehouse) {
    var entity = findActiveEntityByBusinessUnitCode(warehouse.businessUnitCode);
    if (entity != null) {
      entity.archivedAt = warehouse.archivedAt == null ? LocalDateTime.now() : warehouse.archivedAt;
    }
  }

  @Override
  public Warehouse findWarehouseById(Long id) {
    var entity = find("id = ?1 and archivedAt is null", id).firstResult();
    return entity == null ? null : entity.toWarehouse();
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    var entity = findActiveEntityByBusinessUnitCode(buCode);
    return entity == null ? null : entity.toWarehouse();
  }

  /**
   * Finds the active database entity shared by lookup, update and archive operations.
   *
   * @param businessUnitCode exact business identity to look up
   * @return active entity, or null when no active version exists
   */
  private DbWarehouse findActiveEntityByBusinessUnitCode(String businessUnitCode) {
    return find("businessUnitCode = ?1 and archivedAt is null", businessUnitCode).firstResult();
  }

  @Override
  public long countActiveByLocation(String location, String excludedCode) {
    return excludedCode == null
        ? count("location = ?1 and archivedAt is null", location)
        : count(
                "location = ?1 and archivedAt is null and businessUnitCode <> ?2",
                location,
                excludedCode
        );
  }

  @Override
  public long sumActiveCapacityByLocation(String location, String excludedCode) {
    var query =
        getEntityManager()
            .createQuery(
                "select coalesce(sum(w.capacity), 0) from DbWarehouse w "
                    + "where w.location = :location and w.archivedAt is null"
                    + (excludedCode == null ? "" : " and w.businessUnitCode <> :excludedCode"),
                Long.class)
            .setParameter("location", location);
    if (excludedCode != null) {
      query.setParameter("excludedCode", excludedCode);
    }
    return query.getSingleResult();
  }
}
