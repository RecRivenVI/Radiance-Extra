package com.radiance.extra.integration;

import com.radiance.api.render.SourceIntegration;
import com.simibubi.create.content.equipment.armor.BacktankArmorLayer;
import com.simibubi.create.content.equipment.hats.CreateHatArmorLayer;

public final class CreateLivingLayerIntegration implements SourceIntegration.Geometry {
    @Override
    public String id() {
        return "radiance_extra:create_living_layers";
    }

    @Override
    public boolean independentLivingLayer(Class<?> layer) {
        return layer == CreateHatArmorLayer.class || layer == BacktankArmorLayer.class;
    }
}
