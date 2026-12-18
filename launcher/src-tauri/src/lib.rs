pub mod alt_manager;
pub mod config;
pub mod java;
pub mod minecraft;
pub mod system;

#[cfg(test)]
mod tests {
    use super::alt_manager::AltManager;
    use std::path::PathBuf;

    #[test]
    fn test_clean_nick() {
        assert_eq!(AltManager::clean_nick("  Test_User123  "), "Test_User123");
        assert_eq!(AltManager::clean_nick("test@user!"), "testuser");
        assert_eq!(AltManager::clean_nick("very_long_username_that_exceeds_limit"), "very_long_userna");
    }

    #[test]
    fn test_offline_uuid() {
        let uuid1 = AltManager::offline_uuid("TestUser");
        let uuid2 = AltManager::offline_uuid("TestUser");
        assert_eq!(uuid1, uuid2);

        let uuid3 = AltManager::offline_uuid("OtherUser");
        assert_ne!(uuid1, uuid3);
    }
}