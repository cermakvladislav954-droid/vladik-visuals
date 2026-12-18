use std::path::PathBuf;
use std::fs;
use serde::{Deserialize, Serialize};
use dirs;

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct LauncherConfig {
    #[serde(default = "default_java_path")]
    pub java_path: String,

    #[serde(default = "default_minecraft_dir")]
    pub minecraft_dir: String,

    #[serde(default = "default_memory")]
    pub memory: u64,

    #[serde(default = "default_true")]
    pub auto_update: bool,

    #[serde(default)]
    pub close_on_launch: bool,

    #[serde(default = "default_theme")]
    pub theme: String,

    #[serde(default = "default_language")]
    pub language: String,

    #[serde(default)]
    pub show_console: bool,

    #[serde(skip)]
    pub vladik_visuals_config_dir: PathBuf,
}

fn default_java_path() -> String { String::new() }
fn default_minecraft_dir() -> String { String::new() }
fn default_memory() -> u64 { 4096 }
fn default_true() -> bool { true }
fn default_theme() -> String { "dark".to_string() }
fn default_language() -> String { "uk".to_string() }

impl Default for LauncherConfig {
    fn default() -> Self {
        let config_dir = Self::get_config_dir();
        let mc_dir = Self::get_default_minecraft_dir();
        let vv_config = config_dir.join("vladikvisuals");

        Self {
            java_path: String::new(),
            minecraft_dir: mc_dir.to_string_lossy().to_string(),
            memory: 4096,
            auto_update: true,
            close_on_launch: false,
            theme: "dark".to_string(),
            language: "uk".to_string(),
            show_console: false,
            vladik_visuals_config_dir: vv_config,
        }
    }
}

impl LauncherConfig {
    fn get_config_dir() -> PathBuf {
        dirs::config_dir()
            .unwrap_or_else(|| PathBuf::from("."))
            .join("vladik-visuals-launcher")
    }

    fn get_default_minecraft_dir() -> PathBuf {
        if let Some(appdata) = dirs::data_dir() {
            appdata.join(".minecraft")
        } else if let Some(home) = dirs::home_dir() {
            home.join(".minecraft")
        } else {
            PathBuf::from(".minecraft")
        }
    }

    pub fn load() -> Result<Self, String> {
        let config_dir = Self::get_config_dir();
        let config_file = config_dir.join("config.json");

        if !config_file.exists() {
            let config = Self::default();
            config.save()?;
            return Ok(config);
        }

        let content = fs::read_to_string(&config_file).map_err(|e| e.to_string())?;
        let mut config: LauncherConfig = serde_json::from_str(&content).map_err(|e| e.to_string())?;
        config.vladik_visuals_config_dir = config_dir.join("vladikvisuals");
        Ok(config)
    }

    pub fn save(&self) -> Result<(), String> {
        let config_dir = Self::get_config_dir();
        fs::create_dir_all(&config_dir).map_err(|e| e.to_string())?;
        let config_file = config_dir.join("config.json");
        let content = serde_json::to_string_pretty(self).map_err(|e| e.to_string())?;
        fs::write(config_file, content).map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn get_minecraft_dir(&self) -> PathBuf {
        if self.minecraft_dir.is_empty() {
            Self::get_default_minecraft_dir()
        } else {
            PathBuf::from(&self.minecraft_dir)
        }
    }

    pub fn get_java_path(&self) -> Option<PathBuf> {
        if self.java_path.is_empty() {
            Self::find_java()
        } else {
            Some(PathBuf::from(&self.java_path))
        }
    }

    pub fn set_java_path(&mut self, path: String) {
        self.java_path = path;
    }

    pub fn get_bundled_java_dir() -> PathBuf {
        dirs::data_dir()
            .unwrap_or_else(|| PathBuf::from("."))
            .join("vladik-visuals-launcher")
            .join("java")
    }

    fn find_java() -> Option<PathBuf> {
        // Check common Java locations
        let mut candidates = vec![
            // Windows - JAVA_HOME
            std::env::var("JAVA_HOME").ok().map(|p| PathBuf::from(p).join("bin").join("java.exe")),
            // Windows - PATH
            std::env::var("PATH").ok().and_then(|p| {
                std::env::split_paths(&p).find_map(|dir| {
                    let java = dir.join("java.exe");
                    if java.exists() { Some(java) } else { None }
                })
            }),
            // Windows - Common install locations
            dirs::data_dir().map(|d| d.join("Java").join("jdk-17").join("bin").join("java.exe")),
            dirs::data_dir().map(|d| d.join("Java").join("jdk-21").join("bin").join("java.exe")),
            dirs::data_dir().map(|d| d.join("Java").join("jre-17").join("bin").join("java.exe")),
            dirs::data_dir().map(|d| d.join("Java").join("jre-21").join("bin").join("java.exe")),
            // Windows - Program Files
            std::env::var("ProgramFiles").ok().map(|p| PathBuf::from(p).join("Java").join("jdk-17").join("bin").join("java.exe")),
            std::env::var("ProgramFiles").ok().map(|p| PathBuf::from(p).join("Java").join("jdk-21").join("bin").join("java.exe")),
            std::env::var("ProgramFiles(x86)").ok().map(|p| PathBuf::from(p).join("Java").join("jdk-17").join("bin").join("java.exe")),
            // Linux/Mac
            Some(PathBuf::from("/usr/bin/java")),
            Some(PathBuf::from("/usr/lib/jvm/default-java/bin/java")),
            Some(PathBuf::from("/usr/lib/jvm/java-17-openjdk/bin/java")),
            Some(PathBuf::from("/usr/lib/jvm/java-21-openjdk/bin/java")),
        ];

        // Also check for any jdk/jre in common Windows locations
        if let Ok(program_files) = std::env::var("ProgramFiles") {
            let java_dir = PathBuf::from(program_files).join("Java");
            if java_dir.exists() {
                if let Ok(entries) = fs::read_dir(&java_dir) {
                    for entry in entries.flatten() {
                        let path = entry.path();
                        if path.is_dir() {
                            let java_exe = path.join("bin").join("java.exe");
                            if java_exe.exists() {
                                candidates.push(Some(java_exe));
                            }
                        }
                    }
                }
            }
        }

        candidates.into_iter().flatten().find(|p| p.exists())
    }

    pub fn get_java_args(&self, memory_mb: u64) -> Vec<String> {
        vec![
            format!("-Xmx{}M", memory_mb),
            format!("-Xms{}M", memory_mb.min(1024)),
            "-XX:+UseG1GC".to_string(),
            "-XX:+ParallelRefProcEnabled".to_string(),
            "-XX:MaxGCPauseMillis=200".to_string(),
            "-XX:+UnlockExperimentalVMOptions".to_string(),
            "-XX:+DisableExplicitGC".to_string(),
            "-XX:+AlwaysPreTouch".to_string(),
            "-XX:G1NewSizePercent=30".to_string(),
            "-XX:G1MaxNewSizePercent=40".to_string(),
            "-XX:G1HeapRegionSize=8M".to_string(),
            "-XX:G1ReservePercent=20".to_string(),
            "-XX:G1HeapWastePercent=5".to_string(),
            "-XX:G1MixedGCCountTarget=4".to_string(),
            "-XX:InitiatingHeapOccupancyPercent=15".to_string(),
            "-XX:G1MixedGCLiveThresholdPercent=90".to_string(),
            "-XX:G1RSetUpdatingPauseTimePercent=5".to_string(),
            "-XX:SurvivorRatio=32".to_string(),
            "-XX:+PerfDisableSharedMem".to_string(),
            "-XX:MaxTenuringThreshold=1".to_string(),
            "-Dusing.aikars.flags=https://mcflags.emc.gs".to_string(),
            "-Daikars.new.flags=true".to_string(),
        ]
    }
}