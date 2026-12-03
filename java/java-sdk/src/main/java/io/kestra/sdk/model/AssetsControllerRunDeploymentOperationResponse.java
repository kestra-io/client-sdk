/*
 * Kestra EE
 * All API operations, except for Superadmin-only endpoints, require a tenant identifier in the HTTP path.<br/> Endpoints designated as Superadmin-only are not tenant-scoped.
 *
 *
 *
 */


package io.kestra.sdk.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonTypeName;

/**
 * AssetsControllerRunDeploymentOperationResponse
 */
@JsonPropertyOrder({
  AssetsControllerRunDeploymentOperationResponse.JSON_PROPERTY_EXECUTION_ID,
  AssetsControllerRunDeploymentOperationResponse.JSON_PROPERTY_NAMESPACE,
  AssetsControllerRunDeploymentOperationResponse.JSON_PROPERTY_FLOW_ID
})
@JsonTypeName("AssetsController.RunDeploymentOperationResponse")
public class AssetsControllerRunDeploymentOperationResponse {
  public static final String JSON_PROPERTY_EXECUTION_ID = "executionId";
  @jakarta.annotation.Nullable  private String executionId;

  public static final String JSON_PROPERTY_NAMESPACE = "namespace";
  @jakarta.annotation.Nullable  private String namespace;

  public static final String JSON_PROPERTY_FLOW_ID = "flowId";
  @jakarta.annotation.Nullable  private String flowId;

  public AssetsControllerRunDeploymentOperationResponse() {
  }

  public AssetsControllerRunDeploymentOperationResponse executionId(@jakarta.annotation.Nullable String executionId) {
    this.executionId = executionId;
    return this;
  }

  @jakarta.annotation.Nullable  @JsonProperty(JSON_PROPERTY_EXECUTION_ID)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public String getExecutionId() {
    return executionId;
  }

  @JsonProperty(JSON_PROPERTY_EXECUTION_ID)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public void setExecutionId(@jakarta.annotation.Nullable String executionId) {
    this.executionId = executionId;
  }

  public AssetsControllerRunDeploymentOperationResponse namespace(@jakarta.annotation.Nullable String namespace) {
    this.namespace = namespace;
    return this;
  }

  @jakarta.annotation.Nullable  @JsonProperty(JSON_PROPERTY_NAMESPACE)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public String getNamespace() {
    return namespace;
  }

  @JsonProperty(JSON_PROPERTY_NAMESPACE)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public void setNamespace(@jakarta.annotation.Nullable String namespace) {
    this.namespace = namespace;
  }

  public AssetsControllerRunDeploymentOperationResponse flowId(@jakarta.annotation.Nullable String flowId) {
    this.flowId = flowId;
    return this;
  }

  @jakarta.annotation.Nullable  @JsonProperty(JSON_PROPERTY_FLOW_ID)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public String getFlowId() {
    return flowId;
  }

  @JsonProperty(JSON_PROPERTY_FLOW_ID)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public void setFlowId(@jakarta.annotation.Nullable String flowId) {
    this.flowId = flowId;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    AssetsControllerRunDeploymentOperationResponse other = (AssetsControllerRunDeploymentOperationResponse) o;
    return Objects.equals(this.executionId, other.executionId) &&
        Objects.equals(this.namespace, other.namespace) &&
        Objects.equals(this.flowId, other.flowId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(executionId, namespace, flowId);
  }

  @Override
  public String toString() {
    return "class AssetsControllerRunDeploymentOperationResponse {\n" +
        "    executionId: " + executionId + "\n" +
        "    namespace: " + namespace + "\n" +
        "    flowId: " + flowId + "\n" +
        "}";
  }
}
