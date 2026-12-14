use std::path::PathBuf;
use std::fs;
use serde::{Deserialize, Serialize};
use uuid::Uuid;

#[derive(Debug, Serialize, Deserialize)]
struct AltsFile {
    alts: Vec<String>,
    #[serde(rename = "activeAlt")]
    active_alt: String,
}

impl Default for AltsFile {
    fn default() -> Self {
        Self { alts: Vec::new(), active_alt: String::new() }
    }
}

#[derive(Clone)]
pub struct AltManager {
    config_dir: PathBuf,
    file_path: PathBuf,
}

impl AltManager {
    pub fn new(config_dir: PathBuf) -> Self {
        let file_path = config_dir.join("alts.json");
        Self { config_dir, file_path }
    }

    fn load_file(&self) -> AltsFile {
        if !self.file_path.exists() {
            return AltsFile::default();
        }

        let content = fs::read_to_string(&self.file_path).unwrap_or_default();
        serde_json::from_str(&content).unwrap_or_default()
    }

    fn save_file(&self, data: &AltsFile) -> Result<(), String> {
        fs::create_dir_all(&self.config_dir).map_err(|e| e.to_string())?;
        let content = serde_json::to_string_pretty(data).map_err(|e| e.to_string())?;
        fs::write(&self.file_path, content).map_err(|e| e.to_string())?;
        Ok(())
    }

    fn clean_nick(name: &str) -> String {
        name.trim()
            .chars()
            .filter(|c| c.is_ascii_alphanumeric() || *c == '_')
            .collect::<String>()
            .chars()
            .take(16)
            .collect()
    }

    pub fn list_alts(&self) -> Vec<String> {
        self.load_file().alts
    }

    pub fn get_active(&self) -> Option<String> {
        let data = self.load_file();
        if data.active_alt.is_empty() { None } else { Some(data.active_alt) }
    }

    pub fn add_alt(&mut self, name: &str) -> Result<(), String> {
        let clean = Self::clean_nick(name);
        if clean.len() < 3 || clean.len() > 16 {
            return Err("Нік має бути від 3 до 16 символів".to_string());
        }
        if !clean.chars().all(|c| c.is_ascii_alphanumeric() || c == '_') {
            return Err("Тільки англійські літери, цифри та _".to_string());
        }

        let mut data = self.load_file();
        if !data.alts.iter().any(|a| a.eq_ignore_ascii_case(&clean)) {
            data.alts.push(clean.clone());
            self.save_file(&data)?;
        }
        Ok(())
    }

    pub fn activate_alt(&mut self, name: &str) -> Result<(), String> {
        let clean = Self::clean_nick(name);
        let mut data = self.load_file();

        if !data.alts.iter().any(|a| a.eq_ignore_ascii_case(&clean)) {
            data.alts.push(clean.clone());
        }
        data.active_alt = clean;
        self.save_file(&data)?;
        Ok(())
    }

    pub fn remove_alt(&mut self, name: &str) -> Result<(), String> {
        let clean = Self::clean_nick(name);
        let mut data = self.load_file();
        data.alts.retain(|a| !a.eq_ignore_ascii_case(&clean));
        if data.active_alt.eq_ignore_ascii_case(&clean) {
            data.active_alt.clear();
        }
        self.save_file(&data)?;
        Ok(())
    }

    pub fn rename_alt(&mut self, old_name: &str, new_name: &str) -> Result<(), String> {
        let old_clean = Self::clean_nick(old_name);
        let new_clean = Self::clean_nick(new_name);

        if new_clean.len() < 3 || new_clean.len() > 16 {
            return Err("Нік має бути від 3 до 16 символів".to_string());
        }

        let mut data = self.load_file();
        let mut found = false;
        for alt in &mut data.alts {
            if alt.eq_ignore_ascii_case(&old_clean) {
                *alt = new_clean.clone();
                found = true;
            }
        }
        if !found {
            return Err("Нік не знайдено".to_string());
        }
        if data.active_alt.eq_ignore_ascii_case(&old_clean) {
            data.active_alt = new_clean;
        }
        self.save_file(&data)?;
        Ok(())
    }

    pub fn clear(&mut self) -> Result<(), String> {
        self.save_file(&AltsFile::default())
    }

    /// Generate offline UUID for a nickname (same as Minecraft does)
    pub fn offline_uuid(name: &str) -> Uuid {
        use md5::{Digest, Md5};

        let mut hasher = Md5::new();
        hasher.update(format!("OfflinePlayer:{}", name).as_bytes());
        let mut bytes: [u8; 16] = hasher.finalize().into();

        // Set version 3 (0011) in bits 4-7 of byte 6
        bytes[6] = (bytes[6] & 0x0f) | 0x30;
        // Set variant 1 (10xx) in bits 6-7 of byte 8
        bytes[8] = (bytes[8] & 0x3f) | 0x80;

        Uuid::from_bytes(bytes)
    }
}