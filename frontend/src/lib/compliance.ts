/** Public privacy and data deletion addresses. Keep in step with the backend's ComplianceProperties. */

export const PUBLIC_API_BASE_URL = "https://api.adilead.com";
export const PRIVACY_URL = "https://adilead.com/privacy";
export const DATA_DELETION_URL = "https://adilead.com/data-deletion";
export const PRIVACY_EMAIL = "info@adilead.com";

export const META_DATA_DELETION_CALLBACK_URL = `${PUBLIC_API_BASE_URL}/api/v1/meta/facebook/data-deletion`;
export const META_DATA_DELETION_STATUS_URL = `${META_DATA_DELETION_CALLBACK_URL}/status/{confirmation_code}`;
