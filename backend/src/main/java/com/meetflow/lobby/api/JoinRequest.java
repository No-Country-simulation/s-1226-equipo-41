package com.meetflow.lobby.api;

import jakarta.validation.constraints.Size;

/** @param name required for guests; accounts join with their own name */
record JoinRequest(@Size(max = 80) String name) {
}
