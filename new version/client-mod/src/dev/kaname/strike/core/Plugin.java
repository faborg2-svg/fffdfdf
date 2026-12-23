package dev.kaname.strike.core;

import java.util.Map;
import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Ersetzt nur das Bild vom Forge-Ladebildschirm. Laden und Fehlerbehandlung bleiben bei Forge. */
@IFMLLoadingPlugin.Name("Kaname Strike Start")
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.TransformerExclusions("dev.kaname.strike.core.")
public class Plugin implements IFMLLoadingPlugin, IClassTransformer {
    @Override
    public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !"net.minecraftforge.fml.client.SplashProgress$3".equals(mapped)) return bytes;
        try {
            ClassNode c = new ClassNode();
            new ClassReader(bytes).accept(c, ClassReader.SKIP_FRAMES);
            for (Object o : c.methods) if (((MethodNode) o).name.equals("run") && ((MethodNode) o).desc.equals("()V") && patch((MethodNode) o)) {
                ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                c.accept(w);
                return w.toByteArray();
            }
            System.out.println("[Kaname Strike] Ladebildschirm: Stelle nicht gefunden, Forge zeichnet selbst.");
        } catch (Throwable e) {
            System.out.println("[Kaname Strike] Ladebildschirm: " + e);
        }
        return bytes;
    }

    /** Springt nach glClear direkt zu unserem Bild und überspringt Logo, Text und Balken von Forge. */
    private static boolean patch(MethodNode m) {
        AbstractInsnNode clear = null, show = null;
        for (AbstractInsnNode n = m.instructions.getFirst(); n != null; n = n.getNext()) {
            if (!(n instanceof MethodInsnNode)) continue;
            String call = ((MethodInsnNode) n).name;
            if (clear == null && call.equals("glClear")) clear = n;
            if (call.equals("acquireUninterruptibly")) show = n.getPrevious();
        }
        if (clear == null || show == null || show.getOpcode() != Opcodes.GETSTATIC) return false;
        LabelNode end = new LabelNode();
        m.instructions.insertBefore(show, end);
        InsnList add = new InsnList();
        add.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/kaname/strike/core/Storm", "draw", "()V", false));
        add.add(new JumpInsnNode(Opcodes.GOTO, end));
        m.instructions.insert(clear, add);
        return true;
    }

    @Override
    public String[] getASMTransformerClass() {
        return new String[] {getClass().getName()};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {}

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
