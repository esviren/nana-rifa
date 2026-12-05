package com.nanarifa.app;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Puente nativo de NANA RIFA.
 *  - sendWhatsApp: abre el chat del número indicado con la imagen y el texto ya adjuntos.
 *  - share: hoja de compartir de Android.
 *  - saveImage: guarda en la galería (Imágenes/NanaRifa).
 *  - saveFile: guarda en Descargas/NanaRifa (CSV, respaldos).
 *  - openUrl: abre un enlace en la app que corresponda.
 */
@CapacitorPlugin(name = "NanaNative")
public class NanaNativePlugin extends Plugin {

    private static final String[] WHATSAPP_PACKAGES = { "com.whatsapp", "com.whatsapp.w4b" };

    private byte[] dataFrom(PluginCall call) {
        String b64 = call.getString("base64");
        if (b64 != null && !b64.isEmpty()) {
            int comma = b64.indexOf(',');
            if (b64.startsWith("data:") && comma > 0) b64 = b64.substring(comma + 1);
            return Base64.decode(b64, Base64.DEFAULT);
        }
        String text = call.getString("text");
        return text == null ? null : text.getBytes(StandardCharsets.UTF_8);
    }

    private String safeName(String name, String def) {
        if (name == null || name.trim().isEmpty()) return def;
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private File writeCache(byte[] data, String filename) throws IOException {
        File dir = new File(getContext().getCacheDir(), "compartir");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudo crear la carpeta temporal");
        File f = new File(dir, filename);
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(data);
        }
        return f;
    }

    private Uri uriFor(File f) {
        return FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
    }

    private boolean isInstalled(String pkg) {
        try {
            getContext().getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @PluginMethod
    public void whatsappStatus(PluginCall call) {
        JSObject r = new JSObject();
        r.put("whatsapp", isInstalled("com.whatsapp"));
        r.put("business", isInstalled("com.whatsapp.w4b"));
        call.resolve(r);
    }

    @PluginMethod
    public void sendWhatsApp(PluginCall call) {
        String phone = call.getString("phone", "");
        phone = phone == null ? "" : phone.replaceAll("\\D", "");
        String text = call.getString("text", "");
        String b64 = call.getString("base64");
        String filename = safeName(call.getString("filename"), "boleta.png");
        String prefer = call.getString("prefer", "");

        try {
            Uri uri = null;
            if (b64 != null && !b64.isEmpty()) {
                int comma = b64.indexOf(',');
                if (b64.startsWith("data:") && comma > 0) b64 = b64.substring(comma + 1);
                uri = uriFor(writeCache(Base64.decode(b64, Base64.DEFAULT), filename));
            }

            String[] order = WHATSAPP_PACKAGES;
            if ("com.whatsapp.w4b".equals(prefer)) order = new String[] { "com.whatsapp.w4b", "com.whatsapp" };

            for (String pkg : order) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setPackage(pkg);
                if (uri != null) {
                    i.setType("image/png");
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.setClipData(ClipData.newRawUri("boleta", uri));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } else {
                    i.setType("text/plain");
                }
                if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
                // Abre directamente el chat de ese número
                if (!phone.isEmpty()) i.putExtra("jid", phone + "@s.whatsapp.net");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    getActivity().startActivity(i);
                    JSObject r = new JSObject();
                    r.put("app", pkg);
                    r.put("attached", uri != null);
                    call.resolve(r);
                    return;
                } catch (ActivityNotFoundException ignored) {
                    // probar el siguiente paquete
                }
            }

            // WhatsApp no instalado: abrir wa.me (navegador o lo que el sistema elija)
            Intent v = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + phone + "?text=" + Uri.encode(text == null ? "" : text)));
            v.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getActivity().startActivity(v);
            JSObject r = new JSObject();
            r.put("app", "url");
            r.put("attached", false);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("No se pudo abrir WhatsApp: " + e.getMessage());
        }
    }

    @PluginMethod
    public void share(PluginCall call) {
        String mime = call.getString("mime", "image/png");
        String filename = safeName(call.getString("filename"), "archivo");
        String text = call.getString("message", "");
        String title = call.getString("title", "Compartir");
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            String b64 = call.getString("base64");
            if (b64 != null && !b64.isEmpty()) {
                int comma = b64.indexOf(',');
                if (b64.startsWith("data:") && comma > 0) b64 = b64.substring(comma + 1);
                Uri uri = uriFor(writeCache(Base64.decode(b64, Base64.DEFAULT), filename));
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, uri);
                i.setClipData(ClipData.newRawUri(filename, uri));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                i.setType("text/plain");
            }
            if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
            Intent chooser = Intent.createChooser(i, title);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            getActivity().startActivity(chooser);
            call.resolve();
        } catch (Exception e) {
            call.reject("No se pudo compartir: " + e.getMessage());
        }
    }

    @PluginMethod
    public void saveImage(PluginCall call) {
        saveToMediaStore(call, true);
    }

    @PluginMethod
    public void saveFile(PluginCall call) {
        saveToMediaStore(call, false);
    }

    private void saveToMediaStore(PluginCall call, boolean image) {
        byte[] data = dataFrom(call);
        if (data == null) {
            call.reject("Sin datos para guardar");
            return;
        }
        String filename = safeName(call.getString("filename"), image ? "imagen.png" : "archivo.txt");
        String mime = call.getString("mime", image ? "image/png" : "text/plain");

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // Android 8–9: sin acceso directo a la galería sin permisos -> se ofrece compartir/guardar
            try {
                Uri uri = uriFor(writeCache(data, filename));
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, uri);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent chooser = Intent.createChooser(i, "Guardar o enviar");
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getActivity().startActivity(chooser);
                JSObject r = new JSObject();
                r.put("saved", false);
                r.put("shared", true);
                call.resolve(r);
            } catch (Exception e) {
                call.reject(e.getMessage());
            }
            return;
        }

        ContentResolver resolver = getContext().getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        String folder = (image ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_DOWNLOADS) + "/NanaRifa";
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, folder);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);

        Uri collection = image
            ? MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            : MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);

        Uri item = null;
        try {
            item = resolver.insert(collection, values);
            if (item == null) throw new IOException("No se pudo crear el archivo");
            try (OutputStream out = resolver.openOutputStream(item)) {
                if (out == null) throw new IOException("No se pudo escribir el archivo");
                out.write(data);
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(item, done, null, null);
            JSObject r = new JSObject();
            r.put("saved", true);
            r.put("folder", image ? "Galería › NanaRifa" : "Descargas › NanaRifa");
            r.put("uri", item.toString());
            call.resolve(r);
        } catch (Exception e) {
            if (item != null) {
                try {
                    resolver.delete(item, null, null);
                } catch (Exception ignored) {}
            }
            call.reject("No se pudo guardar: " + e.getMessage());
        }
    }

    @PluginMethod
    public void openUrl(PluginCall call) {
        String url = call.getString("url");
        if (url == null || url.isEmpty()) {
            call.reject("URL vacía");
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getActivity().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("No se pudo abrir el enlace: " + e.getMessage());
        }
    }
}
