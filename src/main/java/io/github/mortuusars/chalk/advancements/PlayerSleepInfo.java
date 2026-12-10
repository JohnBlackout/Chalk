package io.github.mortuusars.chalk.advancements;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mortuusars.chalk.Chalk;
import net.minecraft.core.BlockPos;
import net.minecraft.util.GsonHelper;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public record PlayerSleepInfo(List<BlockPos> sleepPositions) {
    public static final Codec<PlayerSleepInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.list(BlockPos.CODEC).optionalFieldOf("sleep_positions", Collections.emptyList()).forGetter(PlayerSleepInfo::sleepPositions))
          .apply(instance, PlayerSleepInfo::new));

    public static PlayerSleepInfo deserialize(String serialized) {
        try {
            JsonObject json = GsonHelper.parse(serialized);
            return CODEC.decode(JsonOps.INSTANCE, json)
                  .resultOrPartial(s ->
                        Chalk.LOGGER.error("Failed to deserialize PlayerSleepInfo: {}\nInput: <{}>", s, serialized))
                  .orElse(Pair.of(new PlayerSleepInfo(Collections.emptyList()), null)).getFirst();
        } catch (Exception e) {
            Chalk.LOGGER.error("Failed to deserialize PlayerSleepInfo: {}\nInput: <{}>", e, serialized);
            return new PlayerSleepInfo(Collections.emptyList());
        }
    }

    public String serialize() {
        Optional<JsonElement> encodedElement = CODEC.encodeStart(JsonOps.INSTANCE, this)
              .resultOrPartial(s -> Chalk.LOGGER.error("Failed to serialize PlayerSleepInfo: {}\nInput: <{}>", s, this.toString()));
        return encodedElement.map(JsonElement::toString).orElse("");
    }
}
