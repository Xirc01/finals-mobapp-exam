package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.RequestStatus

internal fun mergeRequestStatusForSync(
    current: RequestStatus?,
    requested: RequestStatus
): RequestStatus = when (current) {
    null, RequestStatus.OPEN -> requested
    RequestStatus.ACCEPTED -> when (requested) {
        RequestStatus.COMPLETED, RequestStatus.CANCELLED -> requested
        else -> current
    }
    RequestStatus.DECLINED,
    RequestStatus.COMPLETED,
    RequestStatus.CANCELLED -> current
}
