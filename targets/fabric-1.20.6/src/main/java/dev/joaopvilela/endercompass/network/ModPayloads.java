package dev.joaopvilela.endercompass.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ModPayloads {
    public static void register() {
        PayloadTypeRegistry.playS2C().register(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC);
    }
    private ModPayloads() {}
}
