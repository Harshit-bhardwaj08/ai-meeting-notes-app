package my.projects.aiproject.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Utility class to check network connectivity
 */
object NetworkUtil {
    /**
     * Check if the device is connected to the internet
     * @param context Application context
     * @return true if connected, false otherwise
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCapabilities = connectivityManager.activeNetwork ?: return false
        val actNw = connectivityManager.getNetworkCapabilities(networkCapabilities) ?: return false
        
        return when {
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            // For other device types like wearables, etc.
            else -> false
        }
    }
    
    /**
     * Check if we should use online AI services
     * This checks both network availability and user preferences
     * 
     * @param context Application context
     * @param forceOffline Whether to force offline mode regardless of connectivity
     * @return true if online services can be used, false otherwise
     */
    fun shouldUseOnlineServices(context: Context, forceOffline: Boolean = false): Boolean {
        // First check if offline mode is forced
        if (forceOffline) return false
        
        // Then check if we have network connectivity
        return isNetworkAvailable(context)
    }
} 