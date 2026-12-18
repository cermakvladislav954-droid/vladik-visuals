use std::path::{Path, PathBuf};
use std::fs;
use std::process::Command;
use tauri::AppHandle;
use tauri_plugin_http::reqwest;
use zip::ZipArchive;
use std::io::Cursor;
use dirs;
use serde::{Deserialize, Serialize};

const JAVA_VERSION: &str = "21";
const ADOPTIUM_API_URL: &str = "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jre/hotspot/normal/eclipse";

#[derive(Debug, Serialize, Deserialize, Clone)]
pub struct JavaInfo {
    pub path: String,
    pub version: String,
    pub is_bundled: bool,
}

#[derive(Debug, Serialize, Deserialize)]
struct AdoptiumRelease {
    #[serde(rename = "binary")]
    binary: AdoptiumBinary,
}

#[derive(Debug, Serialize, Deserialize)]
struct AdoptiumBinary {
    #[serde(rename = "package")]
    package: AdoptiumPackage,
}

#[derive(Debug, Serialize, Deserialize)]
struct AdoptiumPackage {
    #[serde(rename = "link")]
    link: String,
}

/// Get the Java installation directory for bundled JREs
fn get_java_dir() -> PathBuf {
    dirs::data_dir()
        .unwrap_or_else(|| PathBuf::from("."))
        .join("vladik-visuals-launcher")
        .join("java")
}

/// Check if a Java executable is version 21+
async fn check_java_version(java_path: &Path) -> Option<String> {
    let output = Command::new(java_path)
        .arg("-version")
        .output()
        .ok()?;

    let stderr = String::from_utf8_lossy(&output.stderr);
    let version_line = stderr.lines().next()?;

    // Parse version like "openjdk version \"21.0.1\" 2023-10-17"
    if version_line.contains("version") {
        Some(version_line.trim().to_string())
    } else {
        None
    }
}

/// Find system Java 21+
pub async fn find_system_java() -> Option<JavaInfo> {
    let candidates = vec![
        // JAVA_HOME
        std::env::var("JAVA_HOME").ok().map(|p| PathBuf::from(p).join("bin").join("java.exe")),
        // PATH
        std::env::var("PATH").ok().and_then(|p| {
            std::env::split_paths(&p).find_map(|dir| {
                let java = dir.join("java.exe");
                if java.exists() { Some(java) } else { None }
            })
        }),
        // Common locations
        dirs::data_dir().map(|d| d.join("Java").join("jdk-21").join("bin").join("java.exe")),
        dirs::data_dir().map(|d| d.join("Java").join("jre-21").join("bin").join("java.exe")),
        std::env::var("ProgramFiles").ok().map(|p| PathBuf::from(p).join("Java").join("jdk-21").join("bin").join("java.exe")),
        std::env::var("ProgramFiles").ok().map(|p| PathBuf::from(p).join("Java").join("jre-21").join("bin").join("java.exe")),
    ];

    for candidate in candidates.into_iter().flatten() {
        if candidate.exists() {
            if let Some(version) = check_java_version(&candidate).await {
                if version.contains("21") || version.contains("22") || version.contains("23") {
                    return Some(JavaInfo {
                        path: candidate.to_string_lossy().to_string(),
                        version,
                        is_bundled: false,
                    });
                }
            }
        }
    }
    None
}

/// Find bundled Java 21+
pub async fn find_bundled_java() -> Option<JavaInfo> {
    let java_dir = get_java_dir();
    if !java_dir.exists() {
        return None;
    }

    let entries = fs::read_dir(&java_dir).ok()?;
    for entry in entries.flatten() {
        let path = entry.path();
        if path.is_dir() {
            let java_exe = path.join("bin").join("java.exe");
            if java_exe.exists() {
                if let Some(version) = check_java_version(&java_exe).await {
                    if version.contains("21") || version.contains("22") || version.contains("23") {
                        return Some(JavaInfo {
                            path: java_exe.to_string_lossy().to_string(),
                            version,
                            is_bundled: true,
                        });
                    }
                }
            }
        }
    }
    None
}

/// Get the best available Java (bundled preferred, then system)
pub async fn get_best_java() -> Option<JavaInfo> {
    // Prefer bundled Java
    if let Some(java) = find_bundled_java().await {
        return Some(java);
    }
    // Fall back to system Java
    find_system_java().await
}

/// Download and install Temurin JRE 21 from Adoptium
pub async fn install_java(app: &AppHandle, progress_tx: tokio::sync::mpsc::Sender<u8>) -> Result<JavaInfo, String> {
    let java_dir = get_java_dir();
    fs::create_dir_all(&java_dir).map_err(|e| format!("Failed to create java dir: {}", e))?;

    // Get download URL from Adoptium API
    let client = reqwest::Client::new();
    let response = client
        .get(ADOPTIUM_API_URL)
        .header("User-Agent", "VladikVisualsLauncher")
        .send()
        .await
        .map_err(|e| format!("Failed to fetch Adoptium API: {}", e))?;

    if !response.status().is_success() {
        return Err(format!("Adoptium API error: {}", response.status()));
    }

    // The API redirects to the actual download URL
    let download_url = response.url().to_string();

    // Download the zip
    let download_response = client
        .get(&download_url)
        .send()
        .await
        .map_err(|e| format!("Failed to download Java: {}", e))?;

    let total_size = download_response.content_length().unwrap_or(0);
    let mut downloaded = 0u64;
    let mut stream = download_response.bytes_stream();
    let mut bytes = Vec::new();

    use futures_util::StreamExt;
    while let Some(chunk) = stream.next().await {
        let chunk = chunk.map_err(|e| format!("Download error: {}", e))?;
        downloaded += chunk.len() as u64;
        bytes.extend_from_slice(&chunk);

        if total_size > 0 {
            let progress = ((downloaded as f64 / total_size as f64) * 100.0) as u8;
            let _ = progress_tx.send(progress).await;
        }
    }

    // Extract zip
    let cursor = Cursor::new(bytes);
    let mut archive = ZipArchive::new(cursor).map_err(|e| format!("Failed to read zip: {}", e))?;

    // Find the root folder in the zip (usually jdk-21.x.x+xx-jre)
    let root_folder = (0..archive.len())
        .find_map(|i| {
            archive.by_index(i).ok().and_then(|f| {
                let name = f.name().to_string();
                name.split('/').next().map(|s| s.to_string())
            })
        })
        .unwrap_or_else(|| format!("jre-{}", JAVA_VERSION));

    let extract_path = java_dir.join(&root_folder);
    if extract_path.exists() {
        fs::remove_dir_all(&extract_path).map_err(|e| format!("Failed to remove old java: {}", e))?;
    }

    archive.extract(&java_dir).map_err(|e| format!("Failed to extract Java: {}", e))?;

    // Find java.exe in extracted folder
    let java_exe = extract_path.join("bin").join("java.exe");
    if !java_exe.exists() {
        return Err("java.exe not found after extraction".to_string());
    }

    let version = check_java_version(&java_exe).await
        .unwrap_or_else(|| format!("Temurin JRE {}", JAVA_VERSION));

    Ok(JavaInfo {
        path: java_exe.to_string_lossy().to_string(),
        version,
        is_bundled: true,
    })
}

/// Ensure Java 21+ is available (download if needed)
pub async fn ensure_java(app: &AppHandle, progress_tx: tokio::sync::mpsc::Sender<u8>) -> Result<JavaInfo, String> {
    // First check bundled
    if let Some(java) = find_bundled_java().await {
        return Ok(java);
    }

    // Then check system
    if let Some(java) = find_system_java().await {
        return Ok(java);
    }

    // Download and install
    install_java(app, progress_tx).await
}

#[tauri::command]
pub async fn get_java_info() -> Result<Option<JavaInfo>, String> {
    Ok(get_best_java().await)
}

#[tauri::command]
pub async fn install_java_command(app: AppHandle) -> Result<JavaInfo, String> {
    let (tx, mut rx) = tokio::sync::mpsc::channel(100);

    // Emit progress events
    let app_clone = app.clone();
    tokio::spawn(async move {
        while let Some(progress) = rx.recv().await {
            let _ = app_clone.emit("java-install-progress", progress);
        }
    });

    ensure_java(&app, tx).await
}