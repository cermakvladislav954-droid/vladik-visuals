#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use std::path::PathBuf;
use std::process::Command;
use std::sync::Mutex;
use tauri::{Manager, State, WindowEvent};
use tauri_plugin_updater::UpdaterExt;
use serde::{Deserialize, Serialize};

mod alt_manager;
mod config;
mod java;
mod minecraft;
mod system;

use alt_manager::AltManager;
use config::LauncherConfig;
use java::{JavaInfo, ensure_java};
use minecraft::MinecraftEnvironment;

struct AppState {
    config: Mutex<LauncherConfig>,
    alt_manager: Mutex<AltManager>,
    java_info: Mutex<Option<JavaInfo>>,
}

#[derive(Debug, Serialize, Deserialize)]
struct AltInfo {
    alts: Vec<String>,
    active: String,
}

#[derive(Debug, Serialize, Deserialize)]
struct UpdateInfo {
    available: bool,
    version: Option<String>,
    body: Option<String>,
    date: Option<String>,
}

fn main() {
    tauri::Builder::default()
        .plugin(tauri_plugin_updater::Builder::new().build())
        .plugin(tauri_plugin_fs::init())
        .plugin(tauri_plugin_shell::init())
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_process::init())
        .plugin(tauri_plugin_http::init())
        .plugin(tauri_plugin_opener::init())
        .setup(|app| {
            let config = LauncherConfig::load().unwrap_or_default();
            let alt_manager = AltManager::new(config.vladik_visuals_config_dir.clone());

            // Initialize Java info
            let java_info = tauri::async_runtime::block_on(async {
                java::get_best_java().await
            });

            app.manage(AppState {
                config: Mutex::new(config),
                alt_manager: Mutex::new(alt_manager),
                java_info: Mutex::new(java_info),
            });

            // Show window after setup
            if let Some(window) = app.get_webview_window("main") {
                window.show().unwrap();
                window.set_decorations(false).ok();
            }

            Ok(())
        })
        .on_window_event(|window, event| {
            if let WindowEvent::CloseRequested { api, .. } = event {
                let state = window.state::<AppState>();
                let close_to_tray = state.config.lock().map(|c| c.close_on_launch).unwrap_or(false);
                if close_to_tray {
                    api.prevent_close();
                    window.hide().ok();
                }
            }
        })
        .invoke_handler(tauri::generate_handler![
            // Version & update
            get_app_version,
            get_latest_version,
            check_updates,
            install_update,
            restart_app,

            // Alts management
            get_alts,
            add_alt,
            activate_alt,
            remove_alt,
            rename_alt,
            clear_alts,

            // Settings
            get_settings,
            save_settings,
            reset_settings,
            select_java_path,
            select_minecraft_dir,
            test_java_version,
            clear_cache,

            // Java management
            get_java_info,
            install_java_command,

            // Minecraft
            check_minecraft_environment,
            launch_minecraft,
            launch_vanilla,
            open_minecraft_dir,
            open_mods_folder,
            download_mod,
        ])
        .run(tauri::generate_context!())
        .expect("error while running tauri application");
}

// ===== Version & Update Commands =====

#[tauri::command]
async fn get_app_version() -> Result<String, String> {
    Ok(env!("CARGO_PKG_VERSION").to_string())
}

#[tauri::command]
async fn get_latest_version(app: tauri::AppHandle) -> Result<String, String> {
    let updater = app.updater_builder().build().map_err(|e| e.to_string())?;
    let update = updater.check().await.map_err(|e| e.to_string())?;
    Ok(update.map(|u| u.version).unwrap_or_default())
}

#[tauri::command]
async fn check_updates(app: tauri::AppHandle) -> Result<UpdateInfo, String> {
    let updater = app.updater_builder().build().map_err(|e| e.to_string())?;
    let update = updater.check().await.map_err(|e| e.to_string())?;

    Ok(match update {
        Some(u) => UpdateInfo {
            available: true,
            version: Some(u.version),
            body: u.body,
            date: u.date.map(|d| d.to_string()),
        },
        None => UpdateInfo { available: false, version: None, body: None, date: None },
    })
}

#[tauri::command]
async fn install_update(app: tauri::AppHandle) -> Result<bool, String> {
    let updater = app.updater_builder().build().map_err(|e| e.to_string())?;
    let update = updater.check().await.map_err(|e| e.to_string())?;

    if let Some(update) = update {
        update.download_and_install(|_chunk, _total| {}, || {}).await.map_err(|e| e.to_string())?;
        Ok(true)
    } else {
        Ok(false)
    }
}

#[tauri::command]
async fn restart_app(app: tauri::AppHandle) -> Result<(), String> {
    app.restart();
    // app.restart() returns ! (never returns), so this line is unreachable
    // Ok(()) is intentionally omitted
}

// ===== Alts Management Commands =====

#[tauri::command]
async fn get_alts(state: State<'_, AppState>) -> Result<AltInfo, String> {
    let manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    Ok(AltInfo {
        alts: manager.list_alts(),
        active: manager.get_active().unwrap_or_default(),
    })
}

#[tauri::command]
async fn add_alt(state: State<'_, AppState>, name: String) -> Result<(), String> {
    let mut manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    manager.add_alt(&name).map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn activate_alt(state: State<'_, AppState>, name: String) -> Result<(), String> {
    let mut manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    manager.activate_alt(&name).map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn remove_alt(state: State<'_, AppState>, name: String) -> Result<(), String> {
    let mut manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    manager.remove_alt(&name).map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn rename_alt(state: State<'_, AppState>, old_name: String, new_name: String) -> Result<(), String> {
    let mut manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    manager.rename_alt(&old_name, &new_name).map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn clear_alts(state: State<'_, AppState>) -> Result<(), String> {
    let mut manager = state.alt_manager.lock().map_err(|e| e.to_string())?;
    manager.clear().map_err(|e| e.to_string())?;
    Ok(())
}

// ===== Settings Commands =====

#[tauri::command]
async fn get_settings(state: State<'_, AppState>) -> Result<LauncherConfig, String> {
    let config = state.config.lock().map_err(|e| e.to_string())?;
    Ok(config.clone())
}

#[tauri::command]
async fn save_settings(state: State<'_, AppState>, settings: LauncherConfig) -> Result<(), String> {
    let mut config = state.config.lock().map_err(|e| e.to_string())?;
    *config = settings;
    config.save().map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn reset_settings(state: State<'_, AppState>) -> Result<(), String> {
    let mut config = state.config.lock().map_err(|e| e.to_string())?;
    *config = LauncherConfig::default();
    config.save().map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn select_java_path(app: tauri::AppHandle) -> Result<Option<String>, String> {
    use tauri_plugin_dialog::DialogExt;
    let picked = tauri::async_runtime::spawn_blocking(move || {
        app.dialog()
            .file()
            .add_filter("Java Executable", &["exe"])
            .set_title("Оберіть java.exe")
            .blocking_pick_file()
    })
    .await
    .map_err(|e| e.to_string())?;
    Ok(picked
        .and_then(|p| p.into_path().ok())
        .map(|p| p.to_string_lossy().to_string()))
}

#[tauri::command]
async fn select_minecraft_dir(app: tauri::AppHandle) -> Result<Option<String>, String> {
    use tauri_plugin_dialog::DialogExt;
    let picked = tauri::async_runtime::spawn_blocking(move || {
        app.dialog()
            .file()
            .set_title("Оберіть папку .minecraft")
            .blocking_pick_folder()
    })
    .await
    .map_err(|e| e.to_string())?;
    Ok(picked
        .and_then(|p| p.into_path().ok())
        .map(|p| p.to_string_lossy().to_string()))
}

#[tauri::command]
async fn test_java_version(path: String) -> Result<String, String> {
    let output = Command::new(&path)
        .arg("-version")
        .output()
        .map_err(|e| format!("Не вдалося запустити Java: {}", e))?;

    let stderr = String::from_utf8_lossy(&output.stderr);
    let version_line = stderr.lines().next().unwrap_or("");

    if version_line.contains("version") {
        Ok(version_line.trim().to_string())
    } else {
        Err("Не вдалося визначити версію Java".to_string())
    }
}

#[tauri::command]
async fn clear_cache(_state: State<'_, AppState>) -> Result<(), String> {
    let cache_dir = dirs::cache_dir()
        .unwrap_or_else(|| PathBuf::from("."))
        .join("vladik-visuals-launcher");

    if cache_dir.exists() {
        std::fs::remove_dir_all(&cache_dir).map_err(|e| e.to_string())?;
    }
    Ok(())
}

// ===== Minecraft Commands =====

#[tauri::command]
async fn check_minecraft_environment(state: State<'_, AppState>) -> Result<MinecraftEnvironment, String> {
    let config = {
        let guard = state.config.lock().map_err(|e| e.to_string())?;
        guard.clone()
    };
    let env = MinecraftEnvironment::detect(&config).await;
    Ok(env)
}

#[tauri::command]
async fn launch_minecraft(state: State<'_, AppState>, memory: u64) -> Result<(), String> {
    let (config, active_alt) = {
        let config_guard = state.config.lock().map_err(|e| e.to_string())?;
        let alt_guard = state.alt_manager.lock().map_err(|e| e.to_string())?;
        (config_guard.clone(), alt_guard.get_active())
    };
    minecraft::launch(&config, memory, active_alt.as_deref()).await
        .map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn launch_vanilla(state: State<'_, AppState>) -> Result<(), String> {
    let config = {
        let guard = state.config.lock().map_err(|e| e.to_string())?;
        guard.clone()
    };
    minecraft::launch_vanilla(&config).await
        .map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn open_minecraft_dir(state: State<'_, AppState>) -> Result<(), String> {
    let config = state.config.lock().map_err(|e| e.to_string())?;
    let dir = config.get_minecraft_dir();
    if dir.exists() {
        std::process::Command::new("explorer")
            .arg(&dir)
            .spawn()
            .map_err(|e| e.to_string())?;
    }
    Ok(())
}

#[tauri::command]
async fn open_mods_folder(state: State<'_, AppState>) -> Result<(), String> {
    let config = state.config.lock().map_err(|e| e.to_string())?;
    let mods_dir = config.get_minecraft_dir().join("mods");
    if !mods_dir.exists() {
        std::fs::create_dir_all(&mods_dir).map_err(|e| e.to_string())?;
    }
    std::process::Command::new("explorer")
        .arg(&mods_dir)
        .spawn()
        .map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
async fn download_mod(app: tauri::AppHandle, state: State<'_, AppState>) -> Result<String, String> {
    let mc_dir = {
        let config = state.config.lock().map_err(|e| e.to_string())?;
        config.get_minecraft_dir()
    };
    minecraft::download_mod(&app, &mc_dir).await
}

#[tauri::command]
async fn get_java_info(state: State<'_, AppState>) -> Result<Option<JavaInfo>, String> {
    let java_info = state.java_info.lock().map_err(|e| e.to_string())?;
    Ok(java_info.clone())
}

#[tauri::command]
async fn install_java_command(app: tauri::AppHandle, state: State<'_, AppState>) -> Result<JavaInfo, String> {
    let (tx, mut rx) = tokio::sync::mpsc::channel(100);

    // Emit progress events
    let app_clone = app.clone();
    tokio::spawn(async move {
        while let Some(progress) = rx.recv().await {
            let _ = app_clone.emit("java-install-progress", progress);
        }
    });

    let java_info = ensure_java(&app, tx).await?;

    // Update the stored java info
    let mut stored = state.java_info.lock().map_err(|e| e.to_string())?;
    *stored = Some(java_info.clone());

    Ok(java_info)
}