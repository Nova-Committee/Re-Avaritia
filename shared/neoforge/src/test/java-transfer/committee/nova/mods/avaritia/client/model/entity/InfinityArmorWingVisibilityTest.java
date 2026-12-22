package committee.nova.mods.avaritia.client.model.entity;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static committee.nova.mods.avaritia.ContractSources.MAIN_SOURCES;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InfinityArmorWingVisibilityTest {
    private static final Path MODEL_SOURCE = MAIN_SOURCES.resolve("client/model/entity/InfinityArmorModel.java");
    private static final Path SHADER_SOURCE = Path.of(System.getProperty("avaritia.test.resources"),
            "assets/avaritia/shaders/core/cosmic.fsh");

    @Test
    void wingsRequireFullInfinityArmorAndPositiveOpacity() throws IOException {
        String source = Files.readString(MODEL_SOURCE, StandardCharsets.UTF_8).replaceAll("\\s+", "");
        String shader = Files.readString(SHADER_SOURCE, StandardCharsets.UTF_8).replaceAll("\\s+", "");

        assertAll(
                () -> assertTrue(source.contains(
                                "booleanfullInfinityArmor=headItem==ModItems.infinity_helmet.get()" +
                                        "&&chestItem==ModItems.infinity_chestplate.get()" +
                                        "&&legsItem==ModItems.infinity_pants.get()" +
                                        "&&feetItem==ModItems.infinity_boots.get();"),
                        "完整套装判定必须同时检查四个对应装备槽"),
                () -> assertTrue(source.contains("state.getRenderData(AvaritiaClient.INFINITY_WING_ALPHA)"),
                        "模型必须读取每个实体的客户端渐变透明度"),
                () -> assertTrue(source.contains(
                                "if(fullInfinityArmor&&wingAlpha>0.0F){poseStack.pushPose();ModelPartleftWing="),
                        "翅膀渲染必须同时要求完整套装与非零渐变进度"),
                () -> assertTrue(source.contains("ARGB.colorFromFloat(wingAlpha,1.0F,1.0F,1.0F)"),
                        "翼底图顶点颜色必须携带渐变透明度"),
                () -> assertTrue(shader.contains("if(substrateAlpha>0.0)col.a*=vertexColor.a;"),
                        "现代星空盔甲层必须应用翼的顶点透明度"),
                () -> assertTrue(source.contains("if(fullInfinityArmor){submitBodyParts("),
                        "完整套装星空躯干层必须复用同一套装判定")
        );
    }
}
