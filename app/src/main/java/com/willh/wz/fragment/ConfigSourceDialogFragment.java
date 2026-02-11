package com.willh.wz.fragment;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager.LayoutParams;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.willh.wz.Constant;
import com.willh.wz.R;
import com.willh.wz.util.DimenUtil;

public class ConfigSourceDialogFragment extends BaseDialogFragment implements View.OnClickListener {

    public static final int SOURCE_BUILTIN = 0;  // 内置配置
    public static final int SOURCE_LOCAL = 1;    // 本地文件
    public static final int SOURCE_REMOTE = 2;   // 云端配置

    private static final int REQUEST_CODE_SELECT_FILE = 1001;

    private View contextView;
    private RadioGroup rgSource;
    private RadioButton rbBuiltin;
    private RadioButton rbLocal;
    private RadioButton rbRemote;
    private LinearLayout llRemoteUrl;
    private LinearLayout llLocalFile;
    private EditText etRemoteUrl;
    private TextView tvLocalFilePath;
    private Button btnSelectFile;
    private Button btnCancel;
    private Button btnConfirm;
    private Dialog dialog;

    private DialogInterface.OnDismissListener onDismissListener;
    private OnConfigSourceSelectedListener listener;
    private SharedPreferences config;

    private String selectedLocalFilePath;

    public interface OnConfigSourceSelectedListener {
        void onConfigSourceSelected(int sourceType, String sourcePath);
    }

    public static ConfigSourceDialogFragment newInstance() {
        return new ConfigSourceDialogFragment();
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (dialog == null) {
            contextView = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_config_source, null);

            rgSource = contextView.findViewById(R.id.rg_source);
            rbBuiltin = contextView.findViewById(R.id.rb_builtin);
            rbLocal = contextView.findViewById(R.id.rb_local);
            rbRemote = contextView.findViewById(R.id.rb_remote);
            llRemoteUrl = contextView.findViewById(R.id.ll_remote_url);
            llLocalFile = contextView.findViewById(R.id.ll_local_file);
            etRemoteUrl = contextView.findViewById(R.id.et_remote_url);
            tvLocalFilePath = contextView.findViewById(R.id.tv_local_file_path);
            btnSelectFile = contextView.findViewById(R.id.btn_select_file);
            btnCancel = contextView.findViewById(R.id.btn_cancel);
            btnConfirm = contextView.findViewById(R.id.btn_confirm);

            btnSelectFile.setOnClickListener(this);
            btnCancel.setOnClickListener(this);
            btnConfirm.setOnClickListener(this);

            rgSource.setOnCheckedChangeListener((group, checkedId) -> {
                if (checkedId == R.id.rb_builtin) {
                    llLocalFile.setVisibility(View.GONE);
                    llRemoteUrl.setVisibility(View.GONE);
                } else if (checkedId == R.id.rb_local) {
                    llLocalFile.setVisibility(View.VISIBLE);
                    llRemoteUrl.setVisibility(View.GONE);
                } else if (checkedId == R.id.rb_remote) {
                    llLocalFile.setVisibility(View.GONE);
                    llRemoteUrl.setVisibility(View.VISIBLE);
                }
            });

            dialog = new Dialog(getActivity(), R.style.dialog_transparent);
            dialog.setContentView(contextView);
            dialog.setCanceledOnTouchOutside(true);
            Window window = dialog.getWindow();
            window.setGravity(Gravity.CENTER);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            LayoutParams lp = window.getAttributes();
            lp.width = (int) (DimenUtil.getScreenWidth(getActivity()) * 0.85);
            window.setAttributes(lp);
        }

        // 加载保存的配置
        loadSavedConfig();

        return dialog;
    }

    private void loadSavedConfig() {
        if (config == null) {
            config = getActivity().getSharedPreferences("config", Context.MODE_PRIVATE);
        }

        int sourceType = config.getInt(Constant.CONFIG_SOURCE_TYPE, SOURCE_BUILTIN);
        String remoteUrl = config.getString(Constant.CONFIG_REMOTE_URL, Constant.DEFAULT_API_MENU);
        String localPath = config.getString(Constant.CONFIG_LOCAL_FILE_PATH, "");

        if (sourceType == SOURCE_BUILTIN) {
            rbBuiltin.setChecked(true);
            llLocalFile.setVisibility(View.GONE);
            llRemoteUrl.setVisibility(View.GONE);
        } else if (sourceType == SOURCE_LOCAL) {
            rbLocal.setChecked(true);
            llLocalFile.setVisibility(View.VISIBLE);
            llRemoteUrl.setVisibility(View.GONE);
        } else {
            rbRemote.setChecked(true);
            llLocalFile.setVisibility(View.GONE);
            llRemoteUrl.setVisibility(View.VISIBLE);
        }

        etRemoteUrl.setText(remoteUrl);
        if (!TextUtils.isEmpty(localPath)) {
            selectedLocalFilePath = localPath;
            tvLocalFilePath.setText(getFileNameFromPath(localPath));
        }
    }

    private String getFileNameFromPath(String path) {
        if (TextUtils.isEmpty(path)) return "";
        int lastSlash = path.lastIndexOf('/');
        if (lastSlash >= 0 && lastSlash < path.length() - 1) {
            return path.substring(lastSlash + 1);
        }
        return path;
    }

    @Override
    public void onDismiss(DialogInterface dialog) {
        super.onDismiss(dialog);
        if (onDismissListener != null) {
            onDismissListener.onDismiss(dialog);
        }
    }

    public ConfigSourceDialogFragment setOnDismissListener(DialogInterface.OnDismissListener onDismissListener) {
        this.onDismissListener = onDismissListener;
        return this;
    }

    public ConfigSourceDialogFragment setOnConfigSourceSelectedListener(OnConfigSourceSelectedListener listener) {
        this.listener = listener;
        return this;
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_cancel) {
            dismissAllowingStateLoss();
        } else if (id == R.id.btn_confirm) {
            saveAndApplyConfig();
        } else if (id == R.id.btn_select_file) {
            openFilePicker();
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        // 也接受所有文件类型，因为有些文件管理器可能不识别 json
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "*/*"});
        try {
            startActivityForResult(intent, REQUEST_CODE_SELECT_FILE);
        } catch (Exception e) {
            Toast.makeText(getActivity(), R.string.config_no_file_picker, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SELECT_FILE && resultCode == Activity.RESULT_OK) {
            if (data != null && data.getData() != null) {
                Uri uri = data.getData();
                selectedLocalFilePath = uri.toString();
                
                // 获取持久化的读取权限
                try {
                    getActivity().getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
                
                // 显示文件名
                String fileName = getFileNameFromUri(uri);
                tvLocalFilePath.setText(fileName);
            }
        }
    }

    private String getFileNameFromUri(Uri uri) {
        String path = uri.getPath();
        if (path != null) {
            int lastSlash = path.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash < path.length() - 1) {
                return path.substring(lastSlash + 1);
            }
        }
        return uri.getLastPathSegment();
    }

    private void saveAndApplyConfig() {
        int sourceType;
        String sourcePath = "";

        if (rbBuiltin.isChecked()) {
            sourceType = SOURCE_BUILTIN;
            sourcePath = "";  // 内置配置不需要路径
        } else if (rbLocal.isChecked()) {
            sourceType = SOURCE_LOCAL;
            if (TextUtils.isEmpty(selectedLocalFilePath)) {
                Toast.makeText(getActivity(), R.string.config_please_select_file, Toast.LENGTH_SHORT).show();
                return;
            }
            sourcePath = selectedLocalFilePath;
        } else {
            sourceType = SOURCE_REMOTE;
            sourcePath = etRemoteUrl.getText().toString().trim();
            if (TextUtils.isEmpty(sourcePath)) {
                Toast.makeText(getActivity(), R.string.config_please_input_url, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // 保存配置
        if (config == null) {
            config = getActivity().getSharedPreferences("config", Context.MODE_PRIVATE);
        }
        SharedPreferences.Editor editor = config.edit();
        editor.putInt(Constant.CONFIG_SOURCE_TYPE, sourceType);
        if (sourceType == SOURCE_LOCAL) {
            editor.putString(Constant.CONFIG_LOCAL_FILE_PATH, sourcePath);
        } else if (sourceType == SOURCE_REMOTE) {
            editor.putString(Constant.CONFIG_REMOTE_URL, sourcePath);
        }
        editor.apply();

        // 回调
        if (listener != null) {
            listener.onConfigSourceSelected(sourceType, sourcePath);
        }

        dismissAllowingStateLoss();
    }
}

