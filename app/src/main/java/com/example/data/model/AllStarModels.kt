package com.example.data.model

data class ConnectedNodeInfo(
  val nodeId: String,
  val callsign: String?,
  val description: String?,
  val mode: String?,
  val direction: String?,
  val elapsed: String?,
  val isKeyed: Boolean = false,
)

data class AllStarNodeStatus(
  val nodeId: String,
  val label: String,
  val feedRole: String,
  val isOnline: Boolean?,
  val isKeyed: Boolean?,
  val currentTransmittingStations: List<String>,
  val connectedNodes: List<ConnectedNodeInfo>,
  val recentActivity: List<String>,
  val metadata: FeedMetadata,
)

data class W7RptNetworkState(
  val nodes: List<AllStarNodeStatus>,
  val overallMetadata: FeedMetadata,
)
