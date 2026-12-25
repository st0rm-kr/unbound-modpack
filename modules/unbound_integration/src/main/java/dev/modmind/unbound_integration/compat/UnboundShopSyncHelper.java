package dev.modmind.unbound_integration.compat;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pure-Java filesystem bridge for KubeJS unbound_shop_seed.js so ViScriptShop's
 * ldlib2/assets/viscript_shop/shop/unbound_market.shop is always written to the exact
 * runtime directory that ShopHelper.loadShop() reads from (avoiding Rhino Path.resolve quirks).
 */
public final class UnboundShopSyncHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger("UnboundMarket");
    private static final String SHOP_FILE_NAME = "unbound_market.shop";
    private static final String STAMP_FILE_NAME = "unbound_market.version";

    private UnboundShopSyncHelper() {}

    public static File resolveShopDirectory(MinecraftServer server) {
        // 1. Prefer ViScriptShop's own Shop.FORMAT.functionDirectory()
        try {
            Class<?> shopCls = Class.forName("com.viscriptshop.gui.data.Shop");
            Field formatField = shopCls.getField("FORMAT");
            Object format = formatField.get(null);
            if (format != null) {
                Method dirMethod = format.getClass().getMethod("functionDirectory");
                Object dirObj = dirMethod.invoke(format);
                if (dirObj instanceof File dir) {
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    return dir;
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("[UnboundMarket] Fallback from Shop.FORMAT.functionDirectory(): {}", t.toString());
        }

        // 2. Fallback to LDLib2.getAssetsDir()/viscript_shop/shop
        try {
            Class<?> ldlibCls = Class.forName("com.lowdragmc.lowdraglib2.LDLib2");
            Method assetsMethod = ldlibCls.getMethod("getAssetsDir");
            Object assetsObj = assetsMethod.invoke(null);
            if (assetsObj instanceof File assetsDir) {
                File dir = new File(new File(assetsDir, "viscript_shop"), "shop");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                return dir;
            }
        } catch (Throwable t) {
            LOGGER.warn("[UnboundMarket] Fallback from LDLib2.getAssetsDir(): {}", t.toString());
        }

        // 3. Final fallback from server directory
        File base = server.getServerDirectory().toFile();
        File dir = new File(new File(new File(new File(base, "ldlib2"), "assets"), "viscript_shop"), "shop");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static String readStampVersion(File shopDir) {
        if (shopDir == null) {
            return "";
        }
        File shopFile = new File(shopDir, SHOP_FILE_NAME);
        File stampFile = new File(shopDir, STAMP_FILE_NAME);
        if (!shopFile.exists() || shopFile.length() <= 500 || !stampFile.exists()) {
            return "";
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(stampFile.toPath(), NbtAccounter.unlimitedHeap());
            return tag != null ? tag.getString("version") : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static String writeShopAndStamp(MinecraftServer server, File shopDir, CompoundTag shopNbt, String version) throws IOException {
        if (!shopDir.exists()) {
            shopDir.mkdirs();
        }
        Path shopPath = new File(shopDir, SHOP_FILE_NAME).toPath();
        Path stampPath = new File(shopDir, STAMP_FILE_NAME).toPath();

        NbtIo.writeCompressed(shopNbt, shopPath);
        CompoundTag stamp = new CompoundTag();
        stamp.putString("version", version);
        NbtIo.writeCompressed(stamp, stampPath);

        // Clean up any stale files previously written to the game root by the old Rhino Path.resolve bug
        try {
            File rootDir = server.getServerDirectory().toFile();
            if (!rootDir.getCanonicalFile().equals(shopDir.getCanonicalFile())) {
                Files.deleteIfExists(new File(rootDir, SHOP_FILE_NAME).toPath());
                Files.deleteIfExists(new File(rootDir, STAMP_FILE_NAME).toPath());
            }
        } catch (Throwable ignored) {}

        return shopPath.toAbsolutePath().toString();
    }
}
