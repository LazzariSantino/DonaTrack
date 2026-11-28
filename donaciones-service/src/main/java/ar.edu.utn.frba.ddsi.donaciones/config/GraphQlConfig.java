package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import graphql.GraphQLError;
import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.DataFetcherExceptionResolver;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;

// Límites para que una consulta GraphQL no pueda pedir árboles arbitrariamente profundos
// o caros (cada campo pedido cuesta 1), y errores con una clasificación en vez de un
// "INTERNAL_ERROR" genérico.
@Configuration
public class GraphQlConfig {

    @Bean
    public MaxQueryDepthInstrumentation profundidadMaxima(@Value("${donatrack.graphql.profundidad-maxima:8}") int maxima) {
        return new MaxQueryDepthInstrumentation(maxima);
    }

    @Bean
    public MaxQueryComplexityInstrumentation complejidadMaxima(@Value("${donatrack.graphql.complejidad-maxima:200}") int maxima) {
        return new MaxQueryComplexityInstrumentation(maxima);
    }

    @Bean
    public DataFetcherExceptionResolver erroresDeGraphQl() {
        return new DataFetcherExceptionResolverAdapter() {
            @Override
            protected GraphQLError resolveToSingleError(Throwable error, DataFetchingEnvironment entorno) {
                ErrorType tipo;
                if (error instanceof ResourceNotFoundException) {
                    tipo = ErrorType.NOT_FOUND;
                } else if (error instanceof IllegalArgumentException || error instanceof BusinessException) {
                    tipo = ErrorType.BAD_REQUEST;
                } else {
                    return null;
                }
                return GraphQLError.newError()
                        .errorType(tipo)
                        .message(error.getMessage())
                        .path(entorno.getExecutionStepInfo().getPath())
                        .location(entorno.getField().getSourceLocation())
                        .build();
            }
        };
    }
}
