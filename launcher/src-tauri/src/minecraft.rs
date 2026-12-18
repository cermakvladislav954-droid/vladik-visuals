use std::path::{Path, PathBuf};
use std::process::{Command, Stdio};
use std::fs;
use serde::{Deserialize, Serialize};
use crate::config::LauncherConfig;
use tauri::AppHandle;
use reqwest;

#[derive(Debug, Serialize, Deserialize, Clone)]
pub struct MinecraftEnvironment {
    pub java_path: Option<String>,
    pub java_version: Option<String>,
    pub minecraft_dir: String,
    pub mod_installed: bool,
    pub mod_version: Option<String>,
    pub available_memory: u64,
    pub recommended_memory: u64,
}

impl MinecraftEnvironment {
    pub async fn detect(config: &LauncherConfig) -> Self {
        let mc_dir = config.get_minecraft_dir();
        let java_path = config.get_java_path();
        let java_version = if let Some(ref p) = java_path {
            Self::get_java_version(p).await
        } else {
            None
        };

        let (mod_installed, mod_version) = Self::check_mod(&mc_dir).await;

        // Fix: config.memory is in MB, convert to bytes for consistency
        let available_memory = Self::get_available_memory();
        let config_memory_bytes = config.memory * 1024 * 1024; // MB -> bytes
        let recommended_memory = config_memory_bytes
            .min(available_memory.saturating_sub(1024 * 1024 * 1024)) // leave 1GB for system
            .max(2048 * 1024 * 1024); // min 2GB

        Self {
            java_path: java_path.map(|p| p.to_string_lossy().to_string()),
            java_version,
            minecraft_dir: mc_dir.to_string_lossy().to_string(),
            mod_installed,
            mod_version,
            available_memory,
            recommended_memory,
        }
    }

    async fn get_java_version(java_path: &Path) -> Option<String> {
        let output = Command::new(java_path)
            .arg("-version")
            .output()
            .ok()?;

        let stderr = String::from_utf8_lossy(&output.stderr);
        stderr.lines().next().map(|s| s.trim().to_string())
    }

    async fn check_mod(mc_dir: &Path) -> (bool, Option<String>) {
        let mods_dir = mc_dir.join("mods");
        if !mods_dir.exists() {
            return (false, None);
        }

        let entries = match fs::read_dir(&mods_dir) {
            Ok(e) => e,
            Err(_) => return (false, None),
        };
        for entry in entries.flatten() {
            let path = entry.path();
            if path.extension().and_then(|s| s.to_str()) == Some("jar") {
                let name = path.file_name().and_then(|s| s.to_str()).unwrap_or("");
                if name.to_lowercase().contains("vladik") || name.to_lowercase().contains("visuals") {
                    // Try to extract version from filename
                    let version = name.split('-').nth(1).unwrap_or("").trim_end_matches(".jar");
                    return (true, Some(version.to_string()));
                }
            }
        }
        (false, None)
    }
}

/// Download Vladik Visuals mod from GitHub releases
pub async fn download_mod(_app: &AppHandle, mc_dir: &Path) -> Result<String, String> {
    let mods_dir = mc_dir.join("mods");
    fs::create_dir_all(&mods_dir).map_err(|e| e.to_string())?;

    // For now, we'll use a known release URL pattern
    // In production, you'd parse the update assets for the mod jar
    let mod_url = "https://github.com/cermakvladislav954-droid/vladik-visuals/releases/latest/download/vladik-visuals.jar";

    let response = reqwest::get(mod_url).await.map_err(|e| format!("Failed to download mod: {}", e))?;
    if !response.status().is_success() {
        return Err(format!("Mod not found at release URL: {}", response.status()));
    }

    let bytes = response.bytes().await.map_err(|e| e.to_string())?;
    let mod_path = mods_dir.join("vladik-visuals.jar");
    fs::write(&mod_path, bytes).map_err(|e| e.to_string())?;

    Ok(mod_path.to_string_lossy().to_string())
}

impl MinecraftEnvironment {
    fn get_available_memory() -> u64 {
        // Simplified - in reality would use sysinfo crate
        // For now return a reasonable default
        8192 * 1024 * 1024 // 8GB in bytes
    }
}

pub async fn launch(config: &LauncherConfig, memory_mb: u64, username: Option<&str>) -> Result<(), String> {
    let mc_dir = config.get_minecraft_dir();
    let java_path = config.get_java_path()
        .ok_or("Java не знайдена. Вкажіть шлях в налаштуваннях.")?;

    // Check if minecraft directory exists
    if !mc_dir.exists() {
        return Err(format!("Папка Minecraft не знайдена: {}", mc_dir.display()));
    }

    // Find the mod jar
    let mods_dir = mc_dir.join("mods");
    let mod_jar = find_mod_jar(&mods_dir).await?;

    // Build classpath
    let classpath = build_classpath(&mc_dir, &mod_jar).await?;

    // Get main class (Fabric loader)
    let main_class = "net.fabricmc.loader.impl.launch.knot.KnotClient";

    // Generate offline UUID for username
    let username = username.unwrap_or("Player");
    let clean_username = username.chars()
        .filter(|c| c.is_ascii_alphanumeric() || *c == '_')
        .take(16)
        .collect::<String>();

    let offline_uuid = generate_offline_uuid(&clean_username);

    // Build arguments
    let mut args = Vec::new();
    args.extend(config.get_java_args(memory_mb));
    args.push("-cp".to_string());
    args.push(classpath);
    args.push(main_class.to_string());
    args.push("--username".to_string());
    args.push(clean_username);
    args.push("--uuid".to_string());
    args.push(offline_uuid);
    args.push("--accessToken".to_string());
    args.push("0".to_string());
    args.push("--gameDir".to_string());
    args.push(mc_dir.to_string_lossy().to_string());
    args.push("--assetsDir".to_string());
    args.push(mc_dir.join("assets").to_string_lossy().to_string());
    args.push("--version".to_string());
    args.push("fabric-loader".to_string());
    args.push("--versionType".to_string());
    args.push("release".to_string());

    // Launch
    let mut cmd = Command::new(&java_path);
    cmd.args(&args)
        .current_dir(&mc_dir)
        .stdin(Stdio::null())
        .stdout(if config.show_console { Stdio::inherit() } else { Stdio::null() })
        .stderr(if config.show_console { Stdio::inherit() } else { Stdio::null() });

    #[cfg(target_os = "windows")]
    {
        use std::os::windows::process::CommandExt;
        cmd.creation_flags(0x08000000); // CREATE_NO_WINDOW
    }

    cmd.spawn().map_err(|e| format!("Не вдалося запустити Minecraft: {}", e))?;

    Ok(())
}

pub async fn launch_vanilla(config: &LauncherConfig) -> Result<(), String> {
    let mc_dir = config.get_minecraft_dir();
    let java_path = config.get_java_path()
        .ok_or("Java не знайдена")?;

    // Vanilla launch is simpler - just use the vanilla launcher profile
    // This is a placeholder - real implementation would use the version manifest
    let args = vec![
        "-Xmx4G".to_string(),
        "-jar".to_string(),
        mc_dir.join("versions").join("1.21.1").join("1.21.1.jar").to_string_lossy().to_string(),
    ];

    Command::new(&java_path)
        .args(&args)
        .current_dir(&mc_dir)
        .spawn()
        .map_err(|e| e.to_string())?;

    Ok(())
}

async fn find_mod_jar(mods_dir: &Path) -> Result<PathBuf, String> {
    let entries = fs::read_dir(mods_dir).map_err(|e| e.to_string())?;
    for entry in entries.flatten() {
        let path = entry.path();
        if path.extension().and_then(|s| s.to_str()) == Some("jar") {
            let name = path.file_name().and_then(|s| s.to_str()).unwrap_or("");
            if name.to_lowercase().contains("vladik") || name.to_lowercase().contains("visuals") {
                return Ok(path);
            }
        }
    }
    Err("Мод Vladik Visuals не знайдено в папці mods".to_string())
}

async fn build_classpath(mc_dir: &Path, mod_jar: &Path) -> Result<String, String> {
    let libraries_dir = mc_dir.join("libraries");
    let mut classpath = Vec::new();

    // Add mod jar
    classpath.push(mod_jar.to_string_lossy().to_string());

    // Add all libraries
    if libraries_dir.exists() {
        for entry in walkdir::WalkDir::new(&libraries_dir) {
            let entry = entry.map_err(|e| e.to_string())?;
            if entry.path().extension().and_then(|s| s.to_str()) == Some("jar") {
                classpath.push(entry.path().to_string_lossy().to_string());
            }
        }
    }

    // Add fabric loader
    let fabric_loader = mc_dir.join("libraries").join("net").join("fabricmc").join("fabric-loader");
    if fabric_loader.exists() {
        for entry in walkdir::WalkDir::new(&fabric_loader) {
            let entry = entry.map_err(|e| e.to_string())?;
            if entry.path().extension().and_then(|s| s.to_str()) == Some("jar") {
                classpath.push(entry.path().to_string_lossy().to_string());
            }
        }
    }

    // Join with platform separator
    let separator = if cfg!(target_os = "windows") { ";" } else { ":" };
    Ok(classpath.join(separator))
}

fn generate_offline_uuid(username: &str) -> String {
    use md5::{Digest, Md5};

    // Minecraft offline UUID: MD5("OfflinePlayer:" + name) with version=3 and variant=1
    let mut hasher = Md5::new();
    hasher.update(format!("OfflinePlayer:{}", username).as_bytes());
    let mut bytes: [u8; 16] = hasher.finalize().into();

    // Set version 3 (0011) in bits 4-7 of byte 6
    bytes[6] = (bytes[6] & 0x0f) | 0x30;
    // Set variant 1 (10xx) in bits 6-7 of byte 8
    bytes[8] = (bytes[8] & 0x3f) | 0x80;

    format!(
        "{:02x}{:02x}{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}-{:02x}{:02x}{:02x}{:02x}{:02x}{:02x}",
        bytes[0], bytes[1], bytes[2], bytes[3],
        bytes[4], bytes[5],
        bytes[6], bytes[7],
        bytes[8], bytes[9],
        bytes[10], bytes[11], bytes[12], bytes[13], bytes[14], bytes[15]
    )
}