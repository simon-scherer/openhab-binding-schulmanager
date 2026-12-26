package org.openhab.core.thing;
public enum ThingStatusDetail { NONE, NOT_YET_READY, COMMUNICATION_ERROR, CONFIGURATION_ERROR, BRIDGE_OFFLINE;
 public static final OfflineStatus OFFLINE = new OfflineStatus();
 public static final class OfflineStatus {
  public ThingStatusDetail COMMUNICATION_ERROR = ThingStatusDetail.COMMUNICATION_ERROR;
  public ThingStatusDetail CONFIGURATION_ERROR = ThingStatusDetail.CONFIGURATION_ERROR;
  public ThingStatusDetail BRIDGE_OFFLINE = ThingStatusDetail.BRIDGE_OFFLINE; } }
