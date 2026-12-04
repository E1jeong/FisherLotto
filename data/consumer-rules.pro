# Gson maps JSON keys by field name. Keep every DTO field (several login DTOs
# have no @SerializedName) and their constructors.
-keep class com.queentech.data.model.** { *; }

# The news cache serializes this domain model with Gson.
-keep class com.queentech.domain.model.news.NewsArticle { *; }
