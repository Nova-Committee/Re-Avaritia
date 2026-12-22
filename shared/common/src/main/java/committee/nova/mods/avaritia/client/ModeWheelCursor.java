package committee.nova.mods.avaritia.client;

//? if <26.3 {
/*import com.mojang.blaze3d.platform.Window;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

final class ModeWheelCursor {
    private ModeWheelCursor() { }

    static int point(ModeWheelMenu menu, Window window) {
        // After releasing mouse capture, GLFW on X11 can suppress a move back to the warp
        // position. Poll the free cursor for both hover and confirmation, in window units.
        try (var stack = MemoryStack.stackPush()) {
            var x = stack.mallocDouble(1);
            var y = stack.mallocDouble(1);
            //? if >=1.21.11 {
            GLFW.glfwGetCursorPos(window.handle(), x, y);
            //?} else {
            /^GLFW.glfwGetCursorPos(window.getWindow(), x, y);
            ^///?}
            int width = window.getGuiScaledWidth();
            int height = window.getGuiScaledHeight();
            return menu.point(x.get(0) * width / window.getScreenWidth(),
                    y.get(0) * height / window.getScreenHeight(), ModeWheelMath.layout(width, height, menu.size()));
        }
    }
}
*///?}
