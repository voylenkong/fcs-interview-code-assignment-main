package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.AssignFulfilmentOperation;
import com.fulfilment.api.FulfilmentResource;
import com.fulfilment.api.beans.AssignFulfilmentRequest;
import com.fulfilment.api.beans.FulfilmentAssignmentResponse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import org.jboss.resteasy.reactive.ResponseStatus;

/** Implements the generated Fulfilment API using the assignment application port. */
@Path("/fulfilment")
@RequestScoped
@Produces("application/json")
@Consumes("application/json")
public class FulfilmentResourceImpl implements FulfilmentResource {

  private final AssignFulfilmentOperation assignmentOperation;

  /** Supplies the application operation without depending on the database adapter. */
  public FulfilmentResourceImpl(AssignFulfilmentOperation assignmentOperation) {
    this.assignmentOperation = assignmentOperation;
  }

  @Override
  @POST
  @ResponseStatus(201)
  public FulfilmentAssignmentResponse assignFulfilment(@NotNull AssignFulfilmentRequest request) {
    if (request == null
        || request.getStoreId() == null
        || request.getProductId() == null
        || request.getWarehouseId() == null) {
      throw new BadRequestException("Store, product and warehouse identifiers are required.");
    }
    var assignment = new FulfilmentAssignment();
    assignment.storeId = request.getStoreId();
    assignment.productId = request.getProductId();
    assignment.warehouseId = request.getWarehouseId();
    assignmentOperation.assign(assignment);
    var response = new FulfilmentAssignmentResponse();
    response.setId(assignment.id);
    response.setStoreId(assignment.storeId);
    response.setProductId(assignment.productId);
    response.setWarehouseId(assignment.warehouseId);
    return response;
  }
}
