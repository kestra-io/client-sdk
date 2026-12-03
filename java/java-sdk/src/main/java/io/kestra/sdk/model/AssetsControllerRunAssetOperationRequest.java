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
 * AssetsControllerRunAssetOperationRequest
 */
@JsonPropertyOrder({
  AssetsControllerRunAssetOperationRequest.JSON_PROPERTY_NAME,
  AssetsControllerRunAssetOperationRequest.JSON_PROPERTY_NAMESPACE,
  AssetsControllerRunAssetOperationRequest.JSON_PROPERTY_FLOW_ID
})
@JsonTypeName("AssetsController.RunAssetOperationRequest")
public class AssetsControllerRunAssetOperationRequest {
  public static final String JSON_PROPERTY_NAME = "name";
  @jakarta.annotation.Nullable  private String name;

  public static final String JSON_PROPERTY_NAMESPACE = "namespace";
  @jakarta.annotation.Nullable  private String namespace;

  public static final String JSON_PROPERTY_FLOW_ID = "flowId";
  @jakarta.annotation.Nullable  private String flowId;

  public AssetsControllerRunAssetOperationRequest() {
  }

  public AssetsControllerRunAssetOperationRequest name(@jakarta.annotation.Nullable String name) {
    this.name = name;
    return this;
  }

  @jakarta.annotation.Nullable  @JsonProperty(JSON_PROPERTY_NAME)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public String getName() {
    return name;
  }

  @JsonProperty(JSON_PROPERTY_NAME)
  @JsonInclude(value = JsonInclude.Include.USE_DEFAULTS)
  public void setName(@jakarta.annotation.Nullable String name) {
    this.name = name;
  }

  public AssetsControllerRunAssetOperationRequest namespace(@jakarta.annotation.Nullable String namespace) {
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

  public AssetsControllerRunAssetOperationRequest flowId(@jakarta.annotation.Nullable String flowId) {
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
    AssetsControllerRunAssetOperationRequest other = (AssetsControllerRunAssetOperationRequest) o;
    return Objects.equals(this.name, other.name) &&
        Objects.equals(this.namespace, other.namespace) &&
        Objects.equals(this.flowId, other.flowId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, namespace, flowId);
  }

  @Override
  public String toString() {
    return "class AssetsControllerRunAssetOperationRequest {\n" +
        "    name: " + name + "\n" +
        "    namespace: " + namespace + "\n" +
        "    flowId: " + flowId + "\n" +
        "}";
  }
}
