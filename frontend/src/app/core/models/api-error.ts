export interface ApiErrorBody {
  error: {
    code: string;
    message: string;
    correlationId?: string;
    fields?: { field: string; message: string }[];
  };
}
