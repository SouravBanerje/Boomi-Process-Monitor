package com.example.Boomi_Process_Monitor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class BoomiQueryRequest {
    @JsonProperty("QueryFilter")
    private QueryFilter queryFilter;

    public static class QueryFilter {
        private Expression expression;

        public Expression getExpression() { return expression; }
        public void setExpression(Expression expression) { this.expression = expression; }
    }

    public static class Expression {
        private String operator;
        @JsonProperty("nestedExpression")
        private List<NestedExpression> nestedExpression;

        public String getOperator() { return operator; }
        public void setOperator(String operator) { this.operator = operator; }

        public List<NestedExpression> getNestedExpression() { return nestedExpression; }
        public void setNestedExpression(List<NestedExpression> nestedExpression) {
            this.nestedExpression = nestedExpression;
        }
    }

    public static class NestedExpression {
        private List<String> argument;
        private String operator;
        private String property;

        public List<String> getArgument() { return argument; }
        public void setArgument(List<String> argument) { this.argument = argument; }

        public String getOperator() { return operator; }
        public void setOperator(String operator) { this.operator = operator; }

        public String getProperty() { return property; }
        public void setProperty(String property) { this.property = property; }
    }

    public QueryFilter getQueryFilter() { return queryFilter; }
    public void setQueryFilter(QueryFilter queryFilter) { this.queryFilter = queryFilter; }
}