package com.example.Boomi_Process_Monitor.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class BoomiQueryFilter {
    @JsonProperty("QueryFilter")
    private QueryFilter queryFilter;

    public BoomiQueryFilter(QueryFilter queryFilter) {
        this.queryFilter = queryFilter;
    }

    public QueryFilter getQueryFilter() { return queryFilter; }
    public void setQueryFilter(QueryFilter queryFilter) { this.queryFilter = queryFilter; }

    public static class QueryFilter {
        private Expression expression;
        private String cursor;

        public QueryFilter(Expression expression) {
            this.expression = expression;
        }

        public Expression getExpression() { return expression; }
        public void setExpression(Expression expression) { this.expression = expression; }

        public String getCursor() { return cursor; }
        public void setCursor(String cursor) { this.cursor = cursor; }
    }

    public static class Expression {
        private String operator;
        private List<NestedExpression> nestedExpression;

        public Expression(String operator, List<NestedExpression> nestedExpression) {
            this.operator = operator;
            this.nestedExpression = nestedExpression;
        }

        public String getOperator() { return operator; }
        public void setOperator(String operator) { this.operator = operator; }
        public List<NestedExpression> getNestedExpression() { return nestedExpression; }
        public void setNestedExpression(List<NestedExpression> nestedExpression) { this.nestedExpression = nestedExpression; }
    }

    public static class NestedExpression {
        private List<String> argument;
        private String operator;
        private String property;

        public NestedExpression(List<String> argument, String operator, String property) {
            this.argument = argument;
            this.operator = operator;
            this.property = property;
        }

        public List<String> getArgument() { return argument; }
        public void setArgument(List<String> argument) { this.argument = argument; }
        public String getOperator() { return operator; }
        public void setOperator(String operator) { this.operator = operator; }
        public String getProperty() { return property; }
        public void setProperty(String property) { this.property = property; }
    }
}