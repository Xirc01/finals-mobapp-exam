package compose.project.tutorapp.data.remote.firebase

import dev.gitlive.firebase.storage.Data

actual fun ByteArray.toFirebaseStorageData(): Data =
    throw UnsupportedOperationException("Firebase Storage uploads are not configured for iOS.")
