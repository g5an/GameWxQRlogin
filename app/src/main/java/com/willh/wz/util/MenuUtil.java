package com.willh.wz.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.AsyncTask;
import android.text.TextUtils;

import com.willh.wz.Constant;
import com.willh.wz.bean.GameInfo;
import com.willh.wz.bean.Games;
import com.willh.wz.bean.JsonParse;
import com.willh.wz.bean.MenuList;
import com.willh.wz.bean.Version;
import com.willh.wz.fragment.ConfigSourceDialogFragment;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.ParameterizedType;
import java.util.Collections;
import java.util.Map;

public class MenuUtil {

    private static final Map<String, GameInfo> DEFAULT_GAMES = Collections.unmodifiableMap(new Games());

    public static MenuList getMenu(Context context) {
        MenuList menuList = null;
        try {
            String menuJson = FileUtil.readFromFile(new File(context.getFilesDir(), Constant.FILE_MENU));
            if (!TextUtils.isEmpty(menuJson)) {
                menuList = MenuList.parseFormJson(null, menuJson);
                if (menuList != null)
                    menuList.isCache = true;
            }
        } catch (Exception ignore) {
        }
        if (menuList == null) {
            menuList = new MenuList();
            menuList.menu = DEFAULT_GAMES;
        }
        return menuList;
    }

    public static Version getVersion(Context context) {
        Version version = null;
        try {
            String json = FileUtil.readFromFile(new File(context.getFilesDir(), Constant.FILE_VERSION));
            if (!TextUtils.isEmpty(json)) {
                version = Version.parseFormJson(null, json);
                if (version != null)
                    version.isCache = true;
            }
        } catch (Exception ignore) {
        }
        return version;
    }

    public static NetGetTask<Version> getVersion(NetCallBack<Version> callback) {
        return new NetGetTask<>(Constant.API_VERSION, callback);
    }

    public static NetGetTask<MenuList> getMenuTask(NetCallBack<MenuList> callback) {
        return new NetGetTask<>(Constant.API_MENU, callback);
    }

    /**
     * 获取菜单任务 - 支持自定义URL
     */
    public static NetGetTask<MenuList> getMenuTask(String customUrl, NetCallBack<MenuList> callback) {
        return new NetGetTask<>(customUrl, callback);
    }

    /**
     * 获取配置的菜单来源类型
     */
    public static int getConfigSourceType(Context context) {
        SharedPreferences config = context.getSharedPreferences("config", Context.MODE_PRIVATE);
        return config.getInt(Constant.CONFIG_SOURCE_TYPE, ConfigSourceDialogFragment.SOURCE_BUILTIN);
    }

    /**
     * 获取配置的远程URL
     */
    public static String getConfigRemoteUrl(Context context) {
        SharedPreferences config = context.getSharedPreferences("config", Context.MODE_PRIVATE);
        return config.getString(Constant.CONFIG_REMOTE_URL, Constant.DEFAULT_API_MENU);
    }

    /**
     * 获取配置的本地文件路径
     */
    public static String getConfigLocalFilePath(Context context) {
        SharedPreferences config = context.getSharedPreferences("config", Context.MODE_PRIVATE);
        return config.getString(Constant.CONFIG_LOCAL_FILE_PATH, "");
    }

    /**
     * 从本地文件读取菜单
     */
    public static MenuList getMenuFromLocalFile(Context context, String uriString) {
        MenuList menuList = null;
        try {
            Uri uri = Uri.parse(uriString);
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                inputStream.close();
                String json = sb.toString();
                if (!TextUtils.isEmpty(json)) {
                    menuList = MenuList.parseFormJson(null, json);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (menuList == null) {
            menuList = new MenuList();
            menuList.menu = DEFAULT_GAMES;
        }
        return menuList;
    }

    /**
     * 从内置 assets/gameList.json 读取菜单
     */
    public static MenuList getMenuFromAssets(Context context) {
        MenuList menuList = null;
        try {
            String json = FileUtil.getAssetsJson(context);
            if (!TextUtils.isEmpty(json)) {
                menuList = MenuList.parseFormJson(null, json);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (menuList == null) {
            menuList = new MenuList();
            menuList.menu = DEFAULT_GAMES;
        }
        return menuList;
    }

    @SuppressWarnings("all")
    public static class NetGetTask<T> extends AsyncTask<Object, Void, T> {

        private final String url;
        private Class<T> type;
        private NetCallBack<T> callback;

        public NetGetTask(String url, NetCallBack<T> callback) {
            this.url = url;
            this.callback = callback;
            this.type = (Class<T>) ((ParameterizedType) callback.getClass()
                    .getGenericSuperclass()).getActualTypeArguments()[0];
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            if (callback != null) {
                callback.onPreExecute();
            }
        }

        @Override
        protected T doInBackground(Object... objects) {
            String content = HttpClientUtil.doGet(url);
            if (!TextUtils.isEmpty(content)) {
                try {
                    T t = null;
                    if (JsonParse.class.isAssignableFrom(type)) {
                        t = type.newInstance();
                        ((JsonParse<?>) t).parse(content);
                    } else if (String.class.isAssignableFrom(type)) {
                        t = (T) content;
                    }
                    if (callback != null) {
                        return callback.onNetResult(content, t);
                    }
                    return t;
                } catch (Exception e) {
                }
            }
            if (callback != null) {
                return callback.onNetResult(null, null);
            }
            return null;
        }

        @Override
        protected void onPostExecute(T t) {
            super.onPostExecute(t);
            if (callback != null) {
                callback.onExecuted(t);
            }
            clear();
        }

        @Override
        protected void onCancelled(T t) {
            super.onCancelled(t);
            if (callback != null) {
                callback.onCancelled(t);
            }
            clear();
        }

        private void clear() {
            callback = null;
        }

    }

    public abstract static class NetCallBack<T> {

        public void onPreExecute() {

        }

        public void onCancelled(T t) {

        }

        public T onNetResult(String result, T t) {
            return t;
        }

        public void onExecuted(T t) {

        }

    }

}
