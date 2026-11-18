package compose.project.tutorapp.data.remote.firebase

import dev.gitlive.firebase.storage.Data

actual fun ByteArray.toFirebaseStorageData(): Data = Data(this)
