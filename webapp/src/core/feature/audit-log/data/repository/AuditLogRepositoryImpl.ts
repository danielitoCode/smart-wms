import type { AuditLogRepository, AuditLogPage } from '../../domain/repository/AuditLogRepository';
import type { AuditLogQuery } from '../../domain/entity/AuditLogEntry';
import { AuditLogRemoteDataSource } from '../datasource/AuditLogRemoteDataSource';
import { AuditLogMapper } from '../mapper/AuditLogMapper';
import { PageMetadataMapper } from '../../../../infrastructure/api/mapper/PageMetadataMapper';

export class AuditLogRepositoryImpl implements AuditLogRepository {
	constructor(private readonly remote: AuditLogRemoteDataSource) {}

	async list(query: AuditLogQuery = {}): Promise<AuditLogPage> {
		const response = await this.remote.list(query);
		const rows = (response.entries ?? []).map(AuditLogMapper.toDomain);
		return {
			rows,
			...PageMetadataMapper.toDomain(response)
		};
	}
}
