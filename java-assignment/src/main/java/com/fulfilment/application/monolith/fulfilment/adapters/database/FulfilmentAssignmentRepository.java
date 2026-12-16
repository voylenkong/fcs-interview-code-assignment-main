package com.fulfilment.application.monolith.fulfilment.adapters.database;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentAssignmentStore;
import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

/** Adapts the assignment storage port to JPA and SQL counts of distinct warehouses and products. */
@ApplicationScoped
public class FulfilmentAssignmentRepository
    implements FulfilmentAssignmentStore, PanacheRepository<DbFulfilmentAssignment> {

  @Override
  public void create(FulfilmentAssignment assignment) {
    var entity = new DbFulfilmentAssignment();
    var entityManager = getEntityManager();
    entity.store = entityManager.getReference(Store.class, assignment.storeId);
    entity.product = entityManager.getReference(Product.class, assignment.productId);
    entity.warehouse = entityManager.getReference(DbWarehouse.class, assignment.warehouseId);
    persist(entity);
    assignment.id = entity.id;
  }

  @Override
  public FulfilmentAssignment findAssignmentById(Long id) {
    var entity = findById(id);
    return entity == null ? null : entity.toFulfilmentAssignment();
  }

  @Override
  public long countWarehousesByStoreAndProduct(Long storeId, Long productId) {
    return getEntityManager()
        .createQuery(
            "select count(distinct a.warehouse.id) from DbFulfilmentAssignment a "
                + "where a.store.id = :storeId and a.product.id = :productId",
            Long.class)
        .setParameter("storeId", storeId)
        .setParameter("productId", productId)
        .getSingleResult();
  }

  @Override
  public long countWarehousesByStore(Long storeId) {
    return getEntityManager()
        .createQuery(
            "select count(distinct a.warehouse.id) from DbFulfilmentAssignment a "
                + "where a.store.id = :storeId",
            Long.class)
        .setParameter("storeId", storeId)
        .getSingleResult();
  }

  @Override
  public long countProductsByWarehouse(Long warehouseId) {
    return getEntityManager()
        .createQuery(
            "select count(distinct a.product.id) from DbFulfilmentAssignment a "
                + "where a.warehouse.id = :warehouseId",
            Long.class)
        .setParameter("warehouseId", warehouseId)
        .getSingleResult();
  }

  @Override
  public boolean existsByStoreAndProductAndWarehouse(
          Long storeId,
          Long productId,
          Long warehouseId
  ) {
    return count(
            "store.id = ?1 and product.id = ?2 and warehouse.id = ?3",
            storeId,
            productId,
            warehouseId
    ) > 0;
  }

  @Override
  public boolean existsByStoreAndWarehouse(Long storeId, Long warehouseId) {
    return count(
            "store.id = ?1 and warehouse.id = ?2",
            storeId,
            warehouseId
    ) > 0;
  }

  @Override
  public boolean existsByProductAndWarehouse(Long productId, Long warehouseId) {
    return count(
            "product.id = ?1 and warehouse.id = ?2",
            productId,
            warehouseId
    ) > 0;
  }
}
